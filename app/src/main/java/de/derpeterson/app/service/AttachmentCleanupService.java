package de.derpeterson.app.service;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;

import de.derpeterson.app.model.AttachmentCleanupRun;
import de.derpeterson.app.model.AttachmentCleanupRun.Trigger;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.repository.AttachmentCleanupRunRepository;
import de.derpeterson.app.repository.MessageAttachmentRepository;
import de.derpeterson.app.repository.MessageAttachmentRepository.CleanupUsage;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.repository.UserRepository.NotificationTargetRow;
import de.derpeterson.app.security.AdminRolePolicy;
import de.derpeterson.app.websocket.DraftAttachmentsBroadcaster;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentCleanupService {
  private record Job(
      Trigger trigger, Set<Long> scope, boolean force, Instant started, Long ticketId) {}

  private final AttachmentCleanupRunRepository runs;
  private final MessageAttachmentRepository attachments;
  private final UserRepository accounts;
  private final AdminRolePolicy adminRolePolicy;
  private final ConfigService config;
  private final TaskScheduler scheduler;
  private final TransactionTemplate transactions;
  private final DraftAttachmentsBroadcaster broadcaster;
  private final AtomicBoolean running = new AtomicBoolean();

  public boolean canManageCleanup() {
    return adminRolePolicy.canManageSuperadmins();
  }

  public boolean isRunning() {
    adminRolePolicy.requireSuperadmin();
    return running.get();
  }

  public List<NotificationTargetRow> listAccounts() {
    adminRolePolicy.requireSuperadmin();
    return accounts.findAttachmentCleanupAccounts();
  }

  public List<NotificationTargetRow> listHistoryAccounts(Set<Long> accountIds) {
    adminRolePolicy.requireSuperadmin();
    return accountIds.isEmpty() ? List.of() : accounts.findAttachmentCleanupAccounts(accountIds);
  }

  public Page<AttachmentCleanupRun> history(int page, int pageSize) {
    adminRolePolicy.requireSuperadmin();
    return runs.findAll(
        PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "startedAt", "id")));
  }

  /** Eine leere Auswahl ist ausdrücklich ungültig. Null steht ausschließlich für alle Konten. */
  public boolean requestManual(Set<Long> selectedAccounts, boolean force) {
    Long requester = adminRolePolicy.currentSuperadminId();
    Set<Long> scope = selectedAccounts == null ? null : Set.copyOf(selectedAccounts);
    if (scope != null && scope.isEmpty()) {
      throw new IllegalArgumentException(
          "Attachment cleanup requires a nonempty account selection");
    }
    if (!running.compareAndSet(false, true)) {
      return false;
    }
    try {
      scheduler.schedule(
          () -> {
            try {
              adminRolePolicy.requireSuperadmin(requester);
              execute(new Job(Trigger.MANUAL, scope, force, Instant.now(), null));
            } finally {
              running.set(false);
            }
          },
          scheduler.getClock().instant());
      return true;
    } catch (TaskRejectedException rejected) {
      running.set(false);
      throw rejected;
    }
  }

  @Scheduled(fixedDelayString = "PT1M")
  void runAutomaticIfDue() {
    if (!config.getBoolean(ConfigEntry.ATTACHMENT_CLEANUP_ENABLED)
        || !running.compareAndSet(false, true)) {
      return;
    }
    try {
      Instant now = Instant.now();
      Duration interval = Duration.parse(config.getString(ConfigEntry.ATTACHMENT_CLEANUP_INTERVAL));
      boolean due =
          runs.findFirstByTriggerTypeOrderByStartedAtDescIdDesc(Trigger.AUTOMATIC)
              .map(run -> !run.getStartedAt().plus(interval).isAfter(now))
              .orElse(true);
      if (due) {
        execute(new Job(Trigger.AUTOMATIC, null, false, now, null));
      }
    } finally {
      running.set(false);
    }
  }

  /** Der Ticketdienst prüft Vorgang, Berechtigung und Auftraggeber unter der Ticketsperre. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void removeForTicket(Long accountId, Long ticketId) {
    Job job = new Job(Trigger.REQUEST, Set.of(accountId), true, Instant.now(), ticketId);
    if (!running.compareAndSet(false, true)) {
      throw new IllegalStateException("Attachment cleanup is already running");
    }
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCompletion(int completion) {
            try {
              if (completion == STATUS_ROLLED_BACK) {
                TransactionTemplate failureTransaction =
                    new TransactionTemplate(transactions.getTransactionManager());
                failureTransaction.setPropagationBehavior(
                    TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                failureTransaction.executeWithoutResult(_ -> record(job, false, 0, 0));
              }
            } finally {
              running.set(false);
            }
          }
        });
    performCleanup(job);
  }

  private void execute(Job job) {
    try {
      transactions.executeWithoutResult(_ -> performCleanup(job));
    } catch (RuntimeException failure) {
      log.error("Draft attachment cleanup failed: trigger={}", job.trigger(), safeFailure(failure));
      transactions.executeWithoutResult(_ -> record(job, false, 0, 0));
    }
  }

  private void performCleanup(Job job) {
    long removedCount = 0;
    long releasedBytes = 0;
    Set<Long> affectedAccounts = new HashSet<>();
    List<Long> candidates =
        job.scope() == null
            ? attachments.cleanupCandidateOwners(job.started(), job.force())
            : job.scope().stream().sorted().toList();
    for (Long owner : candidates) {
      // Senden, Entfernen und Speichern des Uploads benutzen dieselbe Kontosperre.
      if (accounts.findByIdForUpdate(owner).isEmpty()) {
        continue;
      }
      CleanupUsage usage = attachments.cleanupUsage(owner, job.started(), job.force());
      if (usage.getAttachmentCount() > 0) {
        attachments.deleteCleanupCandidates(owner, job.started(), job.force());
        removedCount += usage.getAttachmentCount();
        releasedBytes += usage.getStoredBytes();
        affectedAccounts.add(owner);
      }
    }
    record(job, true, removedCount, releasedBytes);
    int historyDays = config.getInteger(ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS);
    runs.deleteByStartedAtBefore(job.started().minus(Duration.ofDays(historyDays)));
    broadcaster.afterCleanup(affectedAccounts);
  }

  private void record(Job job, boolean successful, long count, long bytes) {
    Set<Long> scope = job.scope();
    Integer selected = scope == null ? null : scope.size();
    Long target = scope != null && scope.size() == 1 ? scope.iterator().next() : null;
    runs.save(
        new AttachmentCleanupRun(
            job.started(),
            job.trigger(),
            selected,
            target,
            job.ticketId(),
            job.force(),
            successful,
            count,
            bytes));
  }
}
