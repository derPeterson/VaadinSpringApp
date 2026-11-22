package de.derpeterson.app.service;

import de.derpeterson.app.model.SupportTicketEntity.Status;
import de.derpeterson.app.model.enums.EmailStatus;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.repository.EmailQueueRepository;
import de.derpeterson.app.repository.SupportTicketRepository;
import de.derpeterson.app.repository.UserNotificationRepository;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.repository.UserRepository.AccountCounts;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization.Owner;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Zählt vorhandene Verwaltungsdaten innerhalb der aktuell geprüften Sitzung. */
@Service
public class AdminDashboardService {
  private static final List<Status> ACTIVE_TICKET_STATUSES =
      List.of(Status.OPEN, Status.IN_PROGRESS);
  private static final List<EmailStatus> QUEUE_STATUSES =
      List.of(EmailStatus.PENDING, EmailStatus.IN_PROGRESS, EmailStatus.UNKNOWN);

  private final UserRepository userRepository;
  private final SupportTicketRepository supportTicketRepository;
  private final EmailQueueRepository emailQueueRepository;
  private final UserNotificationRepository userNotificationRepository;
  private final UserNotificationService userNotificationService;
  private final UserNotificationPolicy userNotificationPolicy;
  private final TwoFactorAuthorization twoFactorAuthorization;
  private final Clock dashboardClock;

  public enum Period {
    SEVEN_DAYS(7, 1),
    THIRTY_DAYS(30, 7),
    NINETY_DAYS(90, 15);

    private final int days;
    private final int bucketDays;

    Period(int days, int bucketDays) {
      this.days = days;
      this.bucketDays = bucketDays;
    }

    public int days() {
      return days;
    }
  }

  public record Current(
      long userCount,
      long pendingVerificationCount,
      long openTicketCount,
      long inProgressTicketCount,
      long waitingEmailCount,
      long inProgressEmailCount,
      long unknownEmailCount)
      implements Serializable {}

  public record ActivityBucket(
      LocalDate firstDay, LocalDate lastDay, long ticketCount, long sentMessageCount)
      implements Serializable {}

  public record Activity(List<ActivityBucket> buckets, boolean includesSentMessages)
      implements Serializable {
    public Activity {
      buckets = List.copyOf(buckets);
    }
  }

  public record Overview(Current current, Activity activity) {}

  @Autowired
  public AdminDashboardService(
      UserRepository userRepository,
      SupportTicketRepository supportTicketRepository,
      EmailQueueRepository emailQueueRepository,
      UserNotificationRepository userNotificationRepository,
      UserNotificationService userNotificationService,
      UserNotificationPolicy userNotificationPolicy,
      TwoFactorAuthorization twoFactorAuthorization) {
    this(
        userRepository,
        supportTicketRepository,
        emailQueueRepository,
        userNotificationRepository,
        userNotificationService,
        userNotificationPolicy,
        twoFactorAuthorization,
        Clock.systemDefaultZone());
  }

  AdminDashboardService(
      UserRepository userRepository,
      SupportTicketRepository supportTicketRepository,
      EmailQueueRepository emailQueueRepository,
      UserNotificationRepository userNotificationRepository,
      UserNotificationService userNotificationService,
      UserNotificationPolicy userNotificationPolicy,
      TwoFactorAuthorization twoFactorAuthorization,
      Clock dashboardClock) {
    this.userRepository = userRepository;
    this.supportTicketRepository = supportTicketRepository;
    this.emailQueueRepository = emailQueueRepository;
    this.userNotificationRepository = userNotificationRepository;
    this.userNotificationService = userNotificationService;
    this.userNotificationPolicy = userNotificationPolicy;
    this.twoFactorAuthorization = twoFactorAuthorization;
    this.dashboardClock = dashboardClock;
  }

  @Transactional(readOnly = true)
  public Overview loadOverview(HttpSession session, Period period) {
    Owner administrator = requireAdministrator(session);
    return new Overview(loadCurrent(), loadActivity(session, administrator, period));
  }

  @Transactional(readOnly = true)
  public Activity loadActivity(HttpSession session, Period period) {
    return loadActivity(session, requireAdministrator(session), period);
  }

  private Owner requireAdministrator(HttpSession session) {
    Owner administrator = twoFactorAuthorization.owner(session);
    if (administrator.roles().stream().noneMatch(RoleType::isAdministrative)
        || !twoFactorAuthorization.administrationConfirmed(administrator, session)) {
      throw new AccessDeniedException("Fully authenticated administrator required");
    }
    return administrator;
  }

  private Current loadCurrent() {
    AccountCounts accountCounts = userRepository.countAccountsForDashboard();
    Map<Status, Long> ticketCounts = new EnumMap<>(Status.class);
    supportTicketRepository
        .countTicketsByStatus(ACTIVE_TICKET_STATUSES)
        .forEach(count -> ticketCounts.put(count.getStatus(), count.getEntryCount()));
    Map<EmailStatus, Long> emailCounts = new EnumMap<>(EmailStatus.class);
    emailQueueRepository
        .countEmailsByStatus(QUEUE_STATUSES)
        .forEach(count -> emailCounts.put(count.getStatus(), count.getEntryCount()));
    return new Current(
        accountCounts.getTotalCount(),
        accountCounts.getPendingVerificationCount(),
        ticketCounts.getOrDefault(Status.OPEN, 0L),
        ticketCounts.getOrDefault(Status.IN_PROGRESS, 0L),
        emailCounts.getOrDefault(EmailStatus.PENDING, 0L),
        emailCounts.getOrDefault(EmailStatus.IN_PROGRESS, 0L),
        emailCounts.getOrDefault(EmailStatus.UNKNOWN, 0L));
  }

  private Activity loadActivity(HttpSession session, Owner administrator, Period period) {
    Objects.requireNonNull(period);
    boolean includesSentMessages =
        administrator.roles().contains(RoleType.ROLE_SUPERADMIN)
            && userNotificationService.canSend(session);
    Instant referenceTime = dashboardClock.instant();
    ZoneId dashboardZone = dashboardClock.getZone();
    LocalDate today = referenceTime.atZone(dashboardZone).toLocalDate();
    LocalDate firstDay = today.minusDays(period.days - 1L);
    Instant historyCutoff =
        includesSentMessages ? userNotificationPolicy.historyCutoff(referenceTime) : null;

    List<ActivityBucket> activityBuckets = new ArrayList<>();
    for (int offset = 0; offset < period.days; offset += period.bucketDays) {
      LocalDate bucketFirstDay = firstDay.plusDays(offset);
      LocalDate bucketEndDay = firstDay.plusDays(Math.min(offset + period.bucketDays, period.days));
      Instant bucketStartTime = bucketFirstDay.atStartOfDay(dashboardZone).toInstant();
      Instant bucketEndTime = bucketEndDay.atStartOfDay(dashboardZone).toInstant();
      if (bucketEndTime.isAfter(referenceTime)) {
        bucketEndTime = referenceTime;
      }
      long ticketCount =
          supportTicketRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
              bucketStartTime, bucketEndTime);
      long sentMessageCount =
          includesSentMessages
              ? countSentAnnouncements(
                  administrator.id(), bucketStartTime, bucketEndTime, historyCutoff)
              : 0L;
      activityBuckets.add(
          new ActivityBucket(
              bucketFirstDay, bucketEndDay.minusDays(1), ticketCount, sentMessageCount));
    }
    return new Activity(activityBuckets, includesSentMessages);
  }

  private long countSentAnnouncements(
      Long senderUserId, Instant bucketStartTime, Instant bucketEndTime, Instant historyCutoff) {
    Instant visibleStartTime =
        historyCutoff != null && historyCutoff.isAfter(bucketStartTime)
            ? historyCutoff
            : bucketStartTime;
    return visibleStartTime.isBefore(bucketEndTime)
        ? userNotificationRepository.countSentAnnouncements(
            senderUserId, visibleStartTime, bucketEndTime)
        : 0L;
  }
}
