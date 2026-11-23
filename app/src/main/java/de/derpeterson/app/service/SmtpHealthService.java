package de.derpeterson.app.service;

import de.derpeterson.app.config.ConnectionAwareJavaMailSender;
import de.derpeterson.app.config.MailConfig;
import de.derpeterson.app.events.SmtpSettingsChanged;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.MaintenanceService.State;
import jakarta.mail.MessagingException;
import java.time.Duration;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

/** Prüft den SMTP-Verbindungsaufbau ohne Nachrichten zu erzeugen oder zu senden. */
@RequiredArgsConstructor
@Service
@Slf4j
public class SmtpHealthService {
  private static final Duration CHECK_INTERVAL = Duration.ofMinutes(5);

  public enum Status {
    PENDING,
    REACHABLE,
    FAILED,
    PAUSED,
    UNAVAILABLE
  }

  private record Check(long configRevision, Status status) {}

  private final MailConfig mailConfig;
  private final ConfigService configService;
  private final MaintenanceService maintenanceService;
  private final TaskScheduler taskScheduler;
  private final AtomicReference<Check> lastCheckReference =
      new AtomicReference<>(new Check(-1, Status.PENDING));

  @EventListener(ApplicationReadyEvent.class)
  void startScheduledChecks() {
    taskScheduler.scheduleWithFixedDelay(
        this::checkConnection, taskScheduler.getClock().instant(), CHECK_INTERVAL);
  }

  @EventListener
  void scheduleCheckAfterSettingsChange(SmtpSettingsChanged change) {
    try {
      taskScheduler.schedule(
          () -> checkNewSettings(change.revision()), taskScheduler.getClock().instant());
    } catch (TaskRejectedException _) {
      log.debug("SMTP settings saved but follow-up check could not be scheduled");
    }
  }

  private synchronized void checkNewSettings(long revision) {
    if (revision == configService.smtpRevision()
        && revision != lastCheckReference.get().configRevision()) {
      checkConnection();
    }
  }

  synchronized void checkConnection() {
    if (maintenanceService.state() != State.OPEN) {
      lastCheckReference.set(new Check(-1, Status.PENDING));
      return;
    }
    long configRevision = configService.smtpRevision();
    lastCheckReference.set(new Check(configRevision, probeConnection()));
  }

  public Status status() {
    return status(maintenanceService.state());
  }

  public Status status(State maintenanceState) {
    return switch (maintenanceState) {
      case ACTIVE -> Status.PAUSED;
      case UNAVAILABLE -> Status.UNAVAILABLE;
      case OPEN -> {
        Check check = lastCheckReference.get();
        yield check.configRevision() == configService.smtpRevision()
            ? check.status()
            : Status.PENDING;
      }
    };
  }

  private Status probeConnection() {
    try {
      ConnectionAwareJavaMailSender sender = mailConfig.createConfiguredMailSender();
      String host = sender.getHost();
      if (host == null || host.isBlank()) {
        return Status.PENDING;
      }
      Properties options = sender.getJavaMailProperties();
      options.setProperty("mail.smtp.connectiontimeout", "5000");
      options.setProperty("mail.smtp.timeout", "5000");
      options.setProperty("mail.smtp.writetimeout", "5000");
      options.setProperty("mail.debug", "false");
      if (Boolean.TRUE.equals(options.get("mail.smtp.starttls.enable"))) {
        options.setProperty("mail.smtp.starttls.required", "true");
      }
      sender.testConnection();
      return Status.REACHABLE;
    } catch (MessagingException | RuntimeException _) {
      // Das Ergebnis wird im Admin angezeigt. Keine Verbindungsdetails ins Log schreiben.
      return Status.FAILED;
    }
  }
}
