package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.derpeterson.app.model.SupportTicketEntity.Status;
import de.derpeterson.app.model.enums.EmailStatus;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.model.enums.UserNotificationType;
import de.derpeterson.app.repository.EmailQueueRepository;
import de.derpeterson.app.repository.SupportTicketRepository;
import de.derpeterson.app.repository.UserNotificationRepository;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization.Owner;
import de.derpeterson.app.service.AdminDashboardService.Activity;
import de.derpeterson.app.service.AdminDashboardService.ActivityBucket;
import de.derpeterson.app.service.AdminDashboardService.Current;
import de.derpeterson.app.service.AdminDashboardService.Overview;
import de.derpeterson.app.service.AdminDashboardService.Period;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

/** Prüft Berechtigungen, Aggregationen und Zeitgrenzen auf dem aktuellen H2-Schema. */
@SpringJUnitConfig(UserServicePersistenceTest.Config.class)
@Transactional
class AdminDashboardServiceTest {
  private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Europe/Berlin");
  private static final Instant NOW = Instant.parse("2026-11-22T12:00:00Z");
  private static final LocalDate FIRST_DAY = LocalDate.of(2026, 10, 24);

  @Autowired private UserRepository userRepository;
  @Autowired private SupportTicketRepository supportTicketRepository;
  @Autowired private EmailQueueRepository emailQueueRepository;
  @Autowired private UserNotificationRepository userNotificationRepository;
  @Autowired private DataSource dataSource;

  private final MockHttpSession session = new MockHttpSession();
  private final UserNotificationService userNotificationService =
      mock(UserNotificationService.class);
  private final UserNotificationPolicy userNotificationPolicy = mock(UserNotificationPolicy.class);
  private final TwoFactorAuthorization twoFactorAuthorization = mock(TwoFactorAuthorization.class);
  private AdminDashboardService dashboardService;
  private JdbcTemplate jdbcTemplate;
  private Long administratorId;

  @BeforeEach
  void setUp() {
    jdbcTemplate = new JdbcTemplate(dataSource);
    administratorId = insertAccount("admin@example.test", true, false, false);
    dashboardService =
        new AdminDashboardService(
            userRepository,
            supportTicketRepository,
            emailQueueRepository,
            userNotificationRepository,
            userNotificationService,
            userNotificationPolicy,
            twoFactorAuthorization,
            Clock.fixed(NOW, DASHBOARD_ZONE));
  }

  @Test
  void superadminSeesCurrentTotalsAndOnlyOwnRetainedNotificationsWithinThePeriod() {
    authorize(RoleType.ROLE_SUPERADMIN, true);
    when(userNotificationService.canSend(session)).thenReturn(true);
    Instant historyCutoff = FIRST_DAY.plusDays(7).atStartOfDay(DASHBOARD_ZONE).toInstant();
    when(userNotificationPolicy.historyCutoff(NOW)).thenReturn(historyCutoff);

    Long pendingUserId = insertAccount("new@example.test", false, true, false);
    insertAccount("blocked@example.test", false, true, true);

    Instant periodStart = FIRST_DAY.atStartOfDay(DASHBOARD_ZONE).toInstant();
    insertTicket(Status.OPEN, periodStart);
    insertTicket(Status.IN_PROGRESS, historyCutoff);
    insertTicket(Status.CLOSED, NOW.minusSeconds(1));
    insertTicket(Status.CLOSED_BY_REQUESTER, periodStart.minusSeconds(1));
    insertTicket(Status.CLOSED, NOW);

    insertEmail(EmailStatus.PENDING);
    insertEmail(EmailStatus.IN_PROGRESS);
    insertEmail(EmailStatus.UNKNOWN);
    insertEmail(EmailStatus.FAILED);
    insertEmail(EmailStatus.SENT);

    insertNotification(
        "expired",
        administratorId,
        UserNotificationType.ADMIN_ANNOUNCEMENT,
        historyCutoff.minusSeconds(1));
    insertNotification(
        "own", administratorId, UserNotificationType.ADMIN_ANNOUNCEMENT, historyCutoff);
    insertNotification(
        "other-actor", pendingUserId, UserNotificationType.ADMIN_ANNOUNCEMENT, historyCutoff);
    insertNotification(
        "system", administratorId, UserNotificationType.PASSWORD_CHANGED, historyCutoff);
    insertNotification("outside", administratorId, UserNotificationType.ADMIN_ANNOUNCEMENT, NOW);

    Overview overview = dashboardService.loadOverview(session, Period.THIRTY_DAYS);

    assertEquals(new Current(3, 1, 1, 1, 1, 1, 1), overview.current());
    assertTrue(overview.activity().includesSentMessages());
    assertEquals(
        List.of(
            new ActivityBucket(FIRST_DAY, FIRST_DAY.plusDays(6), 1, 0),
            new ActivityBucket(FIRST_DAY.plusDays(7), FIRST_DAY.plusDays(13), 1, 1),
            new ActivityBucket(FIRST_DAY.plusDays(14), FIRST_DAY.plusDays(20), 0, 0),
            new ActivityBucket(FIRST_DAY.plusDays(21), FIRST_DAY.plusDays(27), 0, 0),
            new ActivityBucket(FIRST_DAY.plusDays(28), FIRST_DAY.plusDays(29), 1, 0)),
        overview.activity().buckets());
  }

  @Test
  void adminSeesTicketActivityWithoutTheNotificationHistory() {
    authorize(RoleType.ROLE_ADMIN, true);
    insertNotification(
        "private", administratorId, UserNotificationType.ADMIN_ANNOUNCEMENT, NOW.minusSeconds(1));
    insertTicket(Status.OPEN, NOW.minusSeconds(1));

    Activity activity = dashboardService.loadActivity(session, Period.SEVEN_DAYS);

    assertFalse(activity.includesSentMessages());
    assertEquals(7, activity.buckets().size());
    assertEquals(
        new ActivityBucket(LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 22), 1, 0),
        activity.buckets().getLast());
    verifyNoInteractions(userNotificationService, userNotificationPolicy);
  }

  @Test
  void adminWithoutSecondFactorCannotLoadMetrics() {
    authorize(RoleType.ROLE_ADMIN, false);

    assertThrows(
        AccessDeniedException.class,
        () -> dashboardService.loadOverview(session, Period.THIRTY_DAYS));
  }

  @Test
  void normalUserCannotOpenDashboardActivity() {
    authorize(RoleType.ROLE_USER, true);

    assertThrows(
        AccessDeniedException.class,
        () -> dashboardService.loadActivity(session, Period.NINETY_DAYS));
  }

  private void authorize(RoleType roleType, boolean administrationConfirmed) {
    Owner owner =
        new Owner(administratorId, "admin@example.test", "test", true, true, List.of(roleType));
    when(twoFactorAuthorization.owner(session)).thenReturn(owner);
    when(twoFactorAuthorization.administrationConfirmed(owner, session))
        .thenReturn(administrationConfirmed);
  }

  private Long insertAccount(String email, boolean enabled, boolean pending, boolean blocked) {
    jdbcTemplate.update(
        """
        insert into users
          (email, enabled, verification_pending, administratively_blocked, first_name, last_name,
           status_manually_set, last_activity, version, preferred_locale, status, email_verification_status)
        values (?, ?, ?, ?, 'Demo', 'Konto', false, ?, 0, 'de', 'OFFLINE', ?)
        """,
        email,
        enabled,
        pending,
        blocked,
        NOW.atOffset(ZoneOffset.UTC),
        enabled ? "VERIFIED" : "PENDING");
    return jdbcTemplate.queryForObject("select id from users where email = ?", Long.class, email);
  }

  private void insertTicket(Status status, Instant createdAt) {
    jdbcTemplate.update(
        """
        insert into support_tickets
          (version, owner_id, type, status, subject, created_at, updated_at, public_updated_at)
        values (0, ?, 'RECOVERY', ?, 'Beispiel', ?, ?, ?)
        """,
        administratorId,
        status.name(),
        createdAt.atOffset(ZoneOffset.UTC),
        createdAt.atOffset(ZoneOffset.UTC),
        createdAt.atOffset(ZoneOffset.UTC));
  }

  private void insertEmail(EmailStatus status) {
    jdbcTemplate.update(
        """
        insert into email_queue (retry_count, created_at, user_id, subject, body, email_type, status)
        values (0, ?, ?, 'Beispiel', 'Beispiel', 'VERIFICATION', ?)
        """,
        NOW.atZone(DASHBOARD_ZONE).toLocalDateTime(),
        administratorId,
        status.name());
  }

  private void insertNotification(
      String key, Long senderId, UserNotificationType type, Instant createdAt) {
    jdbcTemplate.update(
        """
        insert into user_notifications (broadcast, recipient_count, sender_id, request_key, type, created_at)
        values (false, 1, ?, ?, ?, ?)
        """,
        senderId,
        key,
        type.name(),
        createdAt.atOffset(ZoneOffset.UTC));
  }
}
