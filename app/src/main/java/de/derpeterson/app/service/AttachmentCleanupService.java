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
import java.time.Duration;
import java.time.Instant;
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
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentCleanupService {
  private final AttachmentCleanupRunRepository runs;
  private final MessageAttachmentRepository attachments;
  private final UserRepository accounts;
  private final AdminRolePolicy adminRolePolicy;
  private final ConfigService config;
  private final TaskScheduler scheduler;
  private final TransactionTemplate transactions;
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
              execute(Trigger.MANUAL, scope, force, Instant.now());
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
        execute(Trigger.AUTOMATIC, null, false, now);
      }
    } finally {
      running.set(false);
    }
  }

  private void execute(Trigger trigger, Set<Long> scope, boolean force, Instant started) {
    try {
      int historyDays = config.getInteger(ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS);
      transactions.executeWithoutResult(status -> {
        long removedCount = 0;
        long releasedBytes = 0;
        for (Long owner : attachments.cleanupCandidateOwners(started, force)) {
          if ((scope != null && !scope.contains(owner))
              || accounts.findByIdForUpdate(owner).isEmpty()) {
            continue;
          }
          // Senden, Entfernen und Speichern des Uploads benutzen dieselbe Kontosperre.
          CleanupUsage usage = attachments.cleanupUsage(owner, started, force);
          if (usage.getAttachmentCount() > 0) {
            attachments.deleteCleanupCandidates(owner, started, force);
            removedCount += usage.getAttachmentCount();
            releasedBytes += usage.getStoredBytes();
          }
        }
        record(trigger, scope, force, started, true, removedCount, releasedBytes);
        runs.deleteByStartedAtBefore(started.minus(Duration.ofDays(historyDays)));
      });
    } catch (RuntimeException failure) {
      log.error("Draft attachment cleanup failed: trigger={}", trigger, safeFailure(failure));
      transactions.executeWithoutResult(
          status -> record(trigger, scope, force, started, false, 0, 0));
    }
  }

  private void record(
      Trigger trigger,
      Set<Long> scope,
      boolean force,
      Instant started,
      boolean successful,
      long count,
      long bytes) {
    Integer selected = scope == null ? null : scope.size();
    Long target = scope != null && scope.size() == 1 ? scope.iterator().next() : null;
    runs.save(
        new AttachmentCleanupRun(
            started, trigger, selected, target, force, successful, count, bytes));
  }
}
