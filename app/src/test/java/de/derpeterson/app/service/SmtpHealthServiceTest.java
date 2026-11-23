package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.derpeterson.app.config.ConnectionAwareJavaMailSender;
import de.derpeterson.app.config.MailConfig;
import de.derpeterson.app.events.SmtpSettingsChanged;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.MaintenanceService.State;
import de.derpeterson.app.service.SmtpHealthService.Status;
import jakarta.mail.AuthenticationFailedException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.TaskScheduler;

class SmtpHealthServiceTest {
  private final MailConfig mailConfig = mock(MailConfig.class);
  private final ConfigService configService = mock(ConfigService.class);
  private final MaintenanceService maintenanceService = mock(MaintenanceService.class);
  private final TaskScheduler scheduler = mock(TaskScheduler.class);
  private final SmtpHealthService health =
      new SmtpHealthService(mailConfig, configService, maintenanceService, scheduler);

  @Test
  void schedulesFirstCheckImmediatelyAndRechecksSavedSettingsIndependently() throws Exception {
    Instant now = Instant.parse("2026-11-23T08:00:00Z");
    when(scheduler.getClock()).thenReturn(Clock.fixed(now, ZoneOffset.UTC));
    when(maintenanceService.state()).thenReturn(State.OPEN);
    ConnectionAwareJavaMailSender sender = mock(ConnectionAwareJavaMailSender.class);
    when(sender.getHost()).thenReturn("mail.example.test");
    when(sender.getJavaMailProperties()).thenReturn(new Properties());
    when(mailConfig.createConfiguredMailSender()).thenReturn(sender);
    ArgumentCaptor<Runnable> periodicTask = ArgumentCaptor.forClass(Runnable.class);

    health.startScheduledChecks();
    verify(scheduler)
        .scheduleWithFixedDelay(periodicTask.capture(), eq(now), eq(Duration.ofMinutes(5)));
    periodicTask.getValue().run();
    assertEquals(Status.REACHABLE, health.status());

    when(configService.smtpRevision()).thenReturn(1L);
    health.scheduleCheckAfterSettingsChange(new SmtpSettingsChanged(1L));

    ArgumentCaptor<Runnable> followUpTask = ArgumentCaptor.forClass(Runnable.class);
    verify(scheduler).schedule(followUpTask.capture(), eq(now));
    assertEquals(Status.PENDING, health.status());
    doThrow(AuthenticationFailedException.class).when(sender).testConnection();
    followUpTask.getValue().run();
    assertEquals(Status.FAILED, health.status());
  }

  @Test
  void reportsFailedAuthenticationAndRecoveryForTheCurrentSmtpSettings() throws Exception {
    ConnectionAwareJavaMailSender sender = mock(ConnectionAwareJavaMailSender.class);
    Properties connectionOptions = new Properties();
    connectionOptions.put("mail.smtp.starttls.enable", true);
    when(sender.getHost()).thenReturn("mail.example.test");
    when(sender.getJavaMailProperties()).thenReturn(connectionOptions);
    when(mailConfig.createConfiguredMailSender()).thenReturn(sender);
    when(maintenanceService.state()).thenReturn(State.OPEN);
    doThrow(AuthenticationFailedException.class).doNothing().when(sender).testConnection();

    assertEquals(Status.PENDING, health.status());
    health.checkConnection();
    assertEquals(Status.FAILED, health.status());
    assertEquals("true", connectionOptions.getProperty("mail.smtp.starttls.required"));

    when(configService.smtpRevision()).thenReturn(1L);
    assertEquals(Status.PENDING, health.status());
    health.checkConnection();
    assertEquals(Status.REACHABLE, health.status());
  }

  @Test
  void pausesTheCheckDuringMaintenance() {
    when(maintenanceService.state()).thenReturn(State.ACTIVE);
    health.checkConnection();
    assertEquals(Status.PAUSED, health.status());
    verifyNoInteractions(mailConfig);
  }
}
