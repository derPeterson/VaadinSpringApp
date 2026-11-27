package de.derpeterson.app.model.enums;

import de.derpeterson.app.config.TokenDurationPolicy;
import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Allgemeine Einzelwerte. Der vollständige bereichsübergreifende Katalog ist ConfigurationCatalog.
 */
@Getter
@RequiredArgsConstructor
public enum ConfigEntry {
  // General Konfiguration
  SERVICE_NAME("service.name", "{ServiceName}"),
  COPYRIGHT_TEXT("copyright.text", "© {year} {serviceName}"),
  BASE_URL("base.url", "http://localhost:8080/"),
  REMEMBER_ME_DURATION("rememberMe.duration", 1209600),
  REMEMBER_ME_SECRET_KEY("rememberMe.secret.key", "change-me-remember-me-secret"),
  USER_AUTO_ABSENT_TIMEOUT("user.auto.absent.timeout", Duration.ofMinutes(10).toString()),
  LOGIN_ATTEMPTS_LIMIT("login.attempts.limit", 10),
  LOGIN_ATTEMPT_WINDOW_SECONDS("login.attempt.window.seconds", 900),
  MAX_SESSIONS_PER_USER("max.sessions.per.user", 3),
  SESSION_TIMEOUT_SECONDS("session.timeout.seconds", 1800),
  SELF_DEACTIVATION_RETENTION_DAYS("account.self-deactivation.retention.days", 30),
  SELF_DEACTIVATION_REMINDER_DAYS("account.self-deactivation.reminder.days", 7),
  MAINTENANCE_MODE("maintenance.mode", false),
  EMAIL_FROM("email.from", "no-reply@example.com"),
  EMAIL_ADMIN("email.admin", "admin@example.com"),
  VERIFICATION_TOKEN_VALID_DURATION(
      "verificationToken.valid.duration", Duration.ofHours(24).toString()),
  VERIFICATION_TOKEN_LIVE_DURATION(
      "verificationToken.live.duration", Duration.ofDays(7).toString()),
  PASSWORD_RESET_TOKEN_VALID_DURATION(
      "passwordResetToken.valid.duration", Duration.ofHours(3).toString()),
  PASSWORD_RESET_TOKEN_LIVE_DURATION(
      "passwordResetToken.live.duration", Duration.ofDays(3).toString()),

  USER_NOTIFICATIONS_INBOX_RETENTION_DAYS("user.notifications.inbox.retention.days", 180),
  USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS("user.notifications.history.retention.days", 365),
  // Die Bezeichner folgen den Startvorgaben. UploadLimits rechnet mit 1.048.576 Byte je MB.
  MESSAGE_IMAGE_UPLOAD_MIB("image.upload.message.mib", 5),
  MESSAGE_FILE_UPLOAD_MB("file.upload.message.mb", 5),
  MESSAGE_IMAGE_MAX_COUNT("image.upload.message.max.count", 3),
  MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR("attachment.message.draft.budget.factor", 3),
  AVATAR_IMAGE_UPLOAD_MIB("image.upload.avatar.mib", 5),
  ATTACHMENT_CLEANUP_ENABLED("attachment.cleanup.enabled", true),
  ATTACHMENT_CLEANUP_HISTORY_DAYS("attachment.cleanup.history.days", 30),
  ATTACHMENT_CLEANUP_INTERVAL("attachment.cleanup.interval", "PT1H"),
  ATTACHMENT_CLEANUP_MINIMUM_AGE("attachment.cleanup.minimum.age", "PT24H"),

  // EMail Konfiguration
  MAIL_HOST("mail.host", "localhost"),
  MAIL_PORT("mail.port", 1025),
  MAIL_USERNAME("mail.username", ""),
  MAIL_PASSWORD("mail.password", ""),
  MAIL_SMTP_AUTH("mail.smtp.auth", true),
  MAIL_SMTP_STARTTLS_ENABLE("mail.smtp.starttls.enable", false),
  MAIL_SMTP_SSL_ENABLE("mail.smtp.ssl.enable", false),
  MAIL_SMTP_SSL_TRUST("mail.smtp.ssl.trust", "*"),
  MAIL_DEBUG("mail.debug", "false"),

  // Thread-Pool Konfiguration
  EMAIL_QUEUE_POOL_SIZE("email.queue.pool.size", 5),
  EMAIL_QUEUE_CAPACITY("email.queue.capacity", 50),
  EMAIL_QUEUE_MAX_RETRY("email.queue.max_retry", 3),
  EMAIL_QUEUE_CLEANUP_HISTORY_DAYS("email.queue.cleanup.history.days", 30),
  EMAIL_QUEUE_CLEANUP_ENABLED("email.queue.cleanup.enabled", false),
  EMAIL_QUEUE_CLEANUP_INTERVAL("email.queue.cleanup.interval", "PT15M"),
  EMAIL_QUEUE_CLEANUP_MINIMUM_AGE("email.queue.cleanup.minimum.age", "PT30M"),
  EMAIL_QUEUE_RETRY_DELAY_SECONDS("email.queue.retry.delay.seconds", 60),
  EMAIL_QUEUE_SENT_LIVE_DURATION("email.queue.sent.live.duration", Duration.ofDays(7).toString());

  private final String key;
  private final Object defaultValue;

  /** Null for unrelated settings; retention is measured after token expiry. */
  public Duration getMinimumTokenDuration() {
    return switch (this) {
      case VERIFICATION_TOKEN_VALID_DURATION, PASSWORD_RESET_TOKEN_VALID_DURATION ->
          TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY;
      case VERIFICATION_TOKEN_LIVE_DURATION, PASSWORD_RESET_TOKEN_LIVE_DURATION ->
          TokenDurationPolicy.MINIMUM_TOKEN_RETENTION;
      default -> null;
    };
  }

  public String getDefaultValueString() {
    return (defaultValue instanceof String defaultString)
        ? defaultString
        : String.valueOf(defaultValue);
  }
}
