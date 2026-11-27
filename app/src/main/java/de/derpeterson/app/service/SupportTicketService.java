package de.derpeterson.app.service;

import de.derpeterson.app.helper.logging.AfterCommitLog;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.SupportReplyEntity;
import de.derpeterson.app.model.SupportReplyEntity.Kind;
import de.derpeterson.app.model.SupportTicketEntity;
import de.derpeterson.app.model.SupportTicketEntity.Status;
import de.derpeterson.app.model.SupportTicketEntity.Type;
import de.derpeterson.app.model.SupportTicketViewerEntity;
import de.derpeterson.app.model.UserEntity;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.model.enums.UserNotificationRelevance;
import de.derpeterson.app.repository.SupportReplyRepository;
import de.derpeterson.app.repository.SupportReplyRepository.UnreadCount;
import de.derpeterson.app.repository.SupportTicketRepository;
import de.derpeterson.app.repository.SupportTicketSpecifications;
import de.derpeterson.app.repository.SupportTicketViewerRepository;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization.Owner;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.service.MessageAttachmentService.DraftAttachments;
import de.derpeterson.app.websocket.SupportTicketBroadcaster;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Kontakt und Bearbeitung ohne jede Methode zum Entsperren oder Ändern eines Faktors. */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketService {
  private static final String CREATED_AT = "createdAt";
  private static final String TICKET_UNAVAILABLE = "Ticket unavailable";
  private static final int SUBJECT_LIMIT = 120;
  public static final int MESSAGE_LIMIT = 2000;
  public static final Duration INSTRUCTION_COOLDOWN = Duration.ofSeconds(60);
  private static final long TICKET_NUMBER_OFFSET = 10_000L;

  private final TwoFactorAuthorization twoFactorAuthorization;
  private final SupportTicketRepository supportTicketRepository;
  private final SupportReplyRepository supportReplyRepository;
  private final SupportTicketViewerRepository supportTicketViewerRepository;
  private final UserRepository userRepository;
  private final EntityManager entityManager;
  private final UserNotificationService userNotificationService;
  private final AccountSecurityMail accountSecurityMail;
  private final EmailQueueService emailQueueService;
  private final MaintenanceService maintenanceService;
  private final SupportTicketBroadcaster supportTicketBroadcaster;
  private final MessageAttachmentService messageAttachmentService;
  private final AttachmentCleanupService attachmentCleanupService;

  public record Ticket(
      Long id,
      Long version,
      String subject,
      Type type,
      Status status,
      Instant updatedAt,
      Instant createdAt,
      Long assignee,
      UserIdentity assigneeIdentity,
      InstructionDelivery instructionDelivery,
      boolean developmentAccount,
      long unreadMessages,
      boolean subscribed,
      boolean subscriptionAllowed,
      UserIdentity requesterIdentity,
      boolean draftStorageReleased)
      implements java.io.Serializable {}

  public enum InstructionBlock {
    NONE,
    EMAIL_PENDING,
    COOLDOWN
  }

  public record InstructionDelivery(Instant availableAt, boolean emailPending)
      implements java.io.Serializable {
    public InstructionBlock blockReason(Instant now) {
      if (emailPending) {
        return InstructionBlock.EMAIL_PENDING;
      }
      if (availableAt != null && now.isBefore(availableAt)) {
        return InstructionBlock.COOLDOWN;
      }
      return InstructionBlock.NONE;
    }
  }

  public enum ReplyAuthor {
    REQUESTER,
    SUPPORT
  }

  public record Reply(
      Long id,
      String body,
      boolean internal,
      Instant createdAt,
      ReplyAuthor author,
      Kind kind,
      Status previousStatus,
      Status nextStatus,
      UserIdentity actor,
      String bodyHtml)
      implements java.io.Serializable {
    public Reply(
        Long id,
        String body,
        boolean internal,
        Instant createdAt,
        ReplyAuthor author,
        Kind kind,
        Status previousStatus,
        Status nextStatus,
        UserIdentity actor) {
      this(id, body, internal, createdAt, author, kind, previousStatus, nextStatus, actor, null);
    }
  }

  public record UserIdentity(String firstName, String lastName, String email)
      implements java.io.Serializable {}

  public record LiveView(
      Long viewerId,
      List<Ticket> visibleTickets,
      Ticket selected,
      List<Reply> messages,
      UserIdentity requester,
      long totalTickets,
      int page,
      int pageSize) {}

  public record InboxQuery(SupportTicketFilter filter, int page, int size) {
    public InboxQuery {
      Objects.requireNonNull(filter);
      if (page < 0 || !List.of(10, 20, 50).contains(size)) {
        throw new IllegalArgumentException("Unsupported ticket page");
      }
    }

    public static InboxQuery all() {
      return new InboxQuery(SupportTicketFilter.ALL, 0, 10);
    }
  }

  public record Activity(Long viewerId, boolean unread) {}

  public SupportTicketBroadcaster events() {
    return supportTicketBroadcaster;
  }

  public static String ticketNumber(Long id) {
    return "#" + (TICKET_NUMBER_OFFSET + id);
  }

  @Transactional(readOnly = true)
  public UserIdentity requesterIdentity(HttpServletRequest httpRequest) {
    return requesterIdentity(twoFactorAuthorization.owner(httpRequest).id());
  }

  private UserIdentity requesterIdentity(Long id) {
    UserEntity user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new AccessDeniedException("Account unavailable"));
    return new UserIdentity(user.getFirstName(), user.getLastName(), user.getEmail());
  }

  @Transactional(readOnly = true)
  public List<Ticket> listTicketsForViewer(HttpServletRequest httpRequest, boolean administration) {
    Owner owner =
        administration
            ? requireAdministrator(httpRequest)
            : twoFactorAuthorization.owner(httpRequest);
    return listTicketsForViewer(owner, administration);
  }

  private List<Ticket> listTicketsForViewer(Owner owner, boolean administration) {
    return administration
        ? inboxView(owner, null, InboxQuery.all()).visibleTickets()
        : buildTicketViews(
            owner,
            supportTicketRepository.own(owner.id(), Type.RECOVERY, PageRequest.of(0, 20)),
            false);
  }

  @Transactional(readOnly = true)
  public List<Ticket> listOwnGeneralTickets(HttpServletRequest request, int page, int size) {
    Owner owner = twoFactorAuthorization.owner(request);
    twoFactorAuthorization.requireSession(request);
    return buildTicketViews(
        owner,
        supportTicketRepository.own(owner.id(), Type.GENERAL, PageRequest.of(page, size)),
        false);
  }

  @Transactional(readOnly = true)
  public Ticket findOwnGeneralTicket(HttpServletRequest request, Long id) {
    SupportTicketEntity ticket = requireAccessibleTicketEntity(request, id, false);
    if (ticket.getType() != Type.GENERAL) {
      throw new AccessDeniedException(TICKET_UNAVAILABLE);
    }
    return buildTicketView(ticket, false);
  }

  /** Direkter Zugriff bleibt auf berechtigte Admins beschränkt, auch außerhalb der letzten 100. */
  @Transactional(readOnly = true)
  public Ticket findForAdministration(
      HttpServletRequest httpRequest, String requestedTicketNumber) {
    Owner owner = requireAdministrator(httpRequest);
    // Nur die sichtbare Dezimalnummer ohne Raute, Leerzeichen oder weitere URL-Anteile zulassen.
    if (requestedTicketNumber == null || !requestedTicketNumber.matches("\\d{1,19}")) {
      return null;
    }
    long ticketId;
    try {
      long publicTicketNumber = Long.parseLong(requestedTicketNumber);
      if (publicTicketNumber <= TICKET_NUMBER_OFFSET) {
        return null;
      }
      ticketId = publicTicketNumber - TICKET_NUMBER_OFFSET;
    } catch (NumberFormatException _) {
      return null;
    }

    return findTicket(owner, ticketId, true);
  }

  private Ticket findTicket(Owner owner, Long ticketId, boolean administration) {
    if (ticketId == null) {
      return null;
    }

    return supportTicketRepository
        .findById(ticketId)
        .map(ticketEntity ->
            buildTicketViews(owner, List.of(ticketEntity), administration).getFirst())
        .orElse(null);
  }

  private List<Ticket> buildTicketViews(
      Owner owner, List<SupportTicketEntity> visibleTicketEntities, boolean administration) {
    if (visibleTicketEntities.isEmpty()) {
      return List.of();
    }

    List<Long> visibleTicketIds =
        visibleTicketEntities.stream().map(SupportTicketEntity::getId).toList();
    Map<Long, Long> unreadReplyCountsByTicketId =
        supportReplyRepository.unreadCounts(visibleTicketIds, owner.id(), administration).stream()
            .collect(Collectors.toMap(UnreadCount::getTicketId, UnreadCount::getAmount));
    Set<Long> subscribedTicketIds =
        administration
            ? Set.copyOf(
                supportTicketViewerRepository.subscribedTickets(owner.id(), visibleTicketIds))
            : Set.of();

    return visibleTicketEntities.stream()
        .map(ticket ->
            buildTicketView(
                ticket,
                administration ? ticket.getUpdatedAt() : ticket.getPublicUpdatedAt(),
                unreadVisible(owner, ticket, administration, subscribedTicketIds)
                    ? unreadReplyCountsByTicketId.getOrDefault(ticket.getId(), 0L)
                    : 0L,
                subscribedTicketIds.contains(ticket.getId()),
                administration && canSubscribe(owner, ticket),
                administration))
        .toList();
  }

  private boolean unreadVisible(
      Owner owner, SupportTicketEntity ticket, boolean administration, Set<Long> subscribed) {
    if (ticket.getStatus() == Status.CLOSED) {
      return false;
    }
    if (!administration
        || ticket.getStatus() == Status.OPEN
        || ticket.getStatus() == Status.CLOSED_BY_REQUESTER && ticket.getAssignee() == null) {
      return true;
    }
    return ticket.getAssignee() != null && owner.id().equals(ticket.getAssignee().getId())
        || subscribed.contains(ticket.getId()) && owner.roles().contains(RoleType.ROLE_SUPERADMIN);
  }

  public Long administratorId(HttpServletRequest httpRequest) {
    return requireAdministrator(httpRequest).id();
  }

  @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
  public LiveView liveView(HttpSession httpSession, boolean administration, Long selectedId) {
    return liveView(
        liveViewer(httpSession, administration), administration, selectedId, InboxQuery.all());
  }

  @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
  public LiveView liveView(
      HttpSession httpSession, boolean administration, Long selectedId, InboxQuery query) {
    return liveView(liveViewer(httpSession, administration), administration, selectedId, query);
  }

  private LiveView liveView(
      Owner owner, boolean administration, Long selectedId, InboxQuery query) {
    if (administration) {
      return inboxView(owner, selectedId, query);
    }
    List<Ticket> values = listTicketsForViewer(owner, false);
    Ticket selected = selectTicket(values, selectedId, false);
    List<Reply> messages =
        selected == null ? List.of() : loadTicketConversation(selected.id(), false);
    UserIdentity requester = messages.isEmpty() ? null : requesterIdentity(owner.id());
    return new LiveView(owner.id(), values, selected, messages, requester, values.size(), 0, 20);
  }

  @Transactional(readOnly = true)
  public LiveView loadTicketInbox(
      HttpServletRequest httpRequest, Long selectedId, InboxQuery query) {
    return inboxView(requireAdministrator(httpRequest), selectedId, query);
  }

  private Specification<SupportTicketEntity> buildViewerTicketSpecification(
      Owner owner, SupportTicketFilter filter) {
    return SupportTicketSpecifications.buildTicketFilterSpecification(
        filter, owner.id(), owner.roles().contains(RoleType.ROLE_SUPERADMIN));
  }

  private LiveView inboxView(Owner owner, Long selectedId, InboxQuery query) {
    Specification<SupportTicketEntity> filter =
        buildViewerTicketSpecification(owner, query.filter());
    Sort order = Sort.by(Sort.Direction.DESC, CREATED_AT, "id");
    long total = supportTicketRepository.count(filter);
    int page = (int) Math.clamp(query.page(), 0, Math.max(0, (total - 1) / query.size()));
    Page<SupportTicketEntity> result =
        supportTicketRepository.findAll(filter, PageRequest.of(page, query.size(), order));
    List<Ticket> values = buildTicketViews(owner, result.getContent(), true);
    Ticket selected =
        values.stream().filter(ticket -> ticket.id().equals(selectedId)).findFirst().orElse(null);
    if (selected == null) {
      selected = findTicket(owner, selectedId, true);
    }
    if (selected != null && !query.filter().matchesMetadata(selected, owner.id())) {
      selected = null;
    }
    List<Reply> messages =
        selected == null ? List.of() : loadTicketConversation(selected.id(), true);
    return new LiveView(
        owner.id(),
        values,
        selected,
        messages,
        null,
        result.getTotalElements(),
        page,
        query.size());
  }

  /**
   * Ermittelt die Listenseite eines berechtigten Vorgangs unter denselben Filter-/Sortierregeln.
   */
  @Transactional(readOnly = true)
  public int findTicketPageIndex(
      HttpServletRequest httpRequest, Long id, SupportTicketFilter filter, int size) {
    Owner owner = requireAdministrator(httpRequest);
    new InboxQuery(filter, 0, size);
    SupportTicketEntity selected =
        supportTicketRepository
            .findById(id)
            .orElseThrow(() -> new AccessDeniedException(TICKET_UNAVAILABLE));
    Instant selectedCreatedAt = selected.getCreatedAt();
    Specification<SupportTicketEntity> preceding =
        (ticket, query, cb) ->
            cb.or(
                cb.greaterThan(ticket.get(CREATED_AT), selectedCreatedAt),
                cb.and(
                    cb.equal(ticket.get(CREATED_AT), selectedCreatedAt),
                    cb.greaterThan(ticket.get("id"), id)));
    return Math.toIntExact(
        supportTicketRepository.count(buildViewerTicketSpecification(owner, filter).and(preceding))
            / size);
  }

  @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
  public Activity loadTicketActivity(HttpSession httpSession) {
    Owner owner = liveViewer(httpSession, true);
    SupportTicketFilter unread =
        new SupportTicketFilter(
            Set.of(), SupportTicketFilter.Assignment.ALL, SupportTicketFilter.Reading.UNREAD, null);
    return new Activity(
        owner.id(), supportTicketRepository.exists(buildViewerTicketSpecification(owner, unread)));
  }

  public static Ticket selectTicket(List<Ticket> values, Long selectedId, boolean administration) {
    Ticket selected =
        values.stream().filter(ticket -> ticket.id().equals(selectedId)).findFirst().orElse(null);
    if (selected == null && !administration && !values.isEmpty()) {
      return values.stream()
          .filter(ticket -> ticket.status().acceptsMessages())
          .findFirst()
          .orElse(values.getFirst());
    }
    return selected;
  }

  @Transactional
  public void setSubscription(HttpServletRequest httpRequest, Long id, boolean subscribed) {
    Owner owner = requireAdministrator(httpRequest);
    SupportTicketEntity ticket = lockTicketEntity(id);
    if (!canSubscribe(owner, ticket)) {
      throw new AccessDeniedException("Subscription unavailable for this ticket");
    }
    SupportTicketViewerEntity ticketViewerEntity = findOrBuildTicketViewerEntity(id, owner.id());
    if (ticketViewerEntity.isSubscribed() != subscribed) {
      ticketViewerEntity.setSubscribed(subscribed);
      supportTicketViewerRepository.save(ticketViewerEntity);
      supportTicketBroadcaster.viewerChanged(owner.id());
    }
  }

  @Transactional
  public boolean markSeen(
      HttpSession httpSession,
      boolean administration,
      Long id,
      Long replyId,
      Long displayedVersion) {
    Owner owner = liveViewer(httpSession, administration);
    SupportTicketEntity ticket = lockTicketEntity(id);
    requireTicketAccess(owner, ticket, administration);
    if (!administration && ticket.getType() != Type.RECOVERY) {
      twoFactorAuthorization.requireSession(httpSession);
    }
    SupportReplyEntity reply = supportReplyRepository.findById(replyId).orElse(null);
    if (reply == null
        || !id.equals(reply.getTicket().getId())
        || !administration && reply.isInternal()) {
      return false;
    }
    SupportTicketViewerEntity ticketViewerEntity = findOrBuildTicketViewerEntity(id, owner.id());
    long previous =
        administration
            ? ticketViewerEntity.getAdminReadThrough()
            : ticketViewerEntity.getRequesterReadThrough();
    boolean changed = replyId > previous;
    if (changed) {
      if (administration) {
        ticketViewerEntity.setAdminReadThrough(replyId);
      } else {
        ticketViewerEntity.setRequesterReadThrough(replyId);
      }
      supportTicketViewerRepository.save(ticketViewerEntity);
      supportTicketBroadcaster.viewerChanged(owner.id());
    }
    boolean notificationRead =
        administration
            && userNotificationService.markTicketSeen(
                owner.id(),
                ticketNumber(id),
                replyId,
                Math.min(ticket.getVersion(), displayedVersion));
    return changed || notificationRead;
  }

  private SupportTicketViewerEntity findOrBuildTicketViewerEntity(Long ticketId, Long userId) {
    return supportTicketViewerRepository
        .findByTicketIdAndUserId(ticketId, userId)
        .orElseGet(() -> {
          SupportTicketViewerEntity row = new SupportTicketViewerEntity();
          row.setTicketId(ticketId);
          row.setUserId(userId);
          return row;
        });
  }

  private boolean canSubscribe(Owner owner, SupportTicketEntity ticket) {
    return ticket.getStatus().acceptsMessages()
        && (owner.roles().contains(RoleType.ROLE_SUPERADMIN)
            || ticket.getAssignee() != null && owner.id().equals(ticket.getAssignee().getId()));
  }

  private Owner liveViewer(HttpSession httpSession, boolean administration) {
    Owner owner = twoFactorAuthorization.owner(httpSession);
    boolean administrator = owner.roles().stream().anyMatch(RoleType::isAdministrative);
    MaintenanceService.State state = maintenanceService.state();
    if (!owner.verifiedContact()
        || state == MaintenanceService.State.UNAVAILABLE
        || state == MaintenanceService.State.ACTIVE && !administrator
        || administration
            && (!administrator
                || !twoFactorAuthorization.administrationConfirmed(owner, httpSession))) {
      throw new AccessDeniedException("Ticket view unavailable");
    }
    return owner;
  }

  @Transactional
  public Ticket createRecovery(HttpServletRequest httpRequest, String description) {
    return createRecovery(httpRequest, description, false, null);
  }

  @Transactional
  public Ticket createFormattedRecovery(HttpServletRequest request, String html) {
    return createRecovery(request, html, true, null);
  }

  @Transactional
  public Ticket createFormattedRecovery(
      HttpServletRequest request, String html, DraftAttachments draftAttachments) {
    return createRecovery(request, html, true, draftAttachments);
  }

  private Ticket createRecovery(
      HttpServletRequest httpRequest,
      String description,
      boolean formatted,
      DraftAttachments draftAttachments) {
    TwoFactorAuthorization.Owner owner = twoFactorAuthorization.owner(httpRequest);
    UserEntity user = requireCurrentTicketOwner(owner);
    if (!owner.verifiedContact()) {
      throw new AccessDeniedException("Verified current account required");
    }
    if (supportTicketRepository.openFor(
                owner.id(), Type.RECOVERY, List.of(Status.OPEN, Status.IN_PROGRESS))
            != 0
        || supportTicketRepository.createdSince(
                owner.id(), Type.RECOVERY, Instant.now().minusSeconds(86400))
            >= 3) {
      throw new IllegalStateException("Recovery request already open or rate limited");
    }
    RichTextContent content = formatted ? RichTextContent.parse(description) : null;
    String body =
        ticketMessageText(httpRequest.getSession(false), description, content, draftAttachments);
    String subject =
        accountSecurityMail.messagePropertiesForRecipient(user).getSupportRecoverySubject();
    SupportTicketEntity ticket = createTicket(user, Type.RECOVERY, subject);
    SupportReplyEntity firstReply =
        appendTicketReply(
            ticket,
            user,
            body,
            ReplyAuthor.REQUESTER,
            false,
            Kind.MESSAGE,
            content == null ? null : content.html());
    if (draftAttachments != null) {
      messageAttachmentService.attachToReply(draftAttachments, firstReply.getId());
    }
    userNotificationService.recordRecoveryRequest(ticketNumber(ticket.getId()), firstReply.getId());
    AfterCommitLog.info(
        log,
        "Recovery support request created: ticketId={}, accountId={}",
        ticket.getId(),
        owner.id());
    return buildTicketView(ticket, false);
  }

  @Transactional
  public Ticket createGeneral(HttpServletRequest request, String subject, String description) {
    Owner owner = twoFactorAuthorization.owner(request);
    twoFactorAuthorization.requireSession(request);
    UserEntity user = requireCurrentTicketOwner(owner);
    String title = validateTicketMessageText(subject, SUBJECT_LIMIT);
    String body = validateTicketMessageText(description, MESSAGE_LIMIT);
    SupportTicketEntity ticket = createTicket(user, Type.GENERAL, title);
    appendTicketReply(ticket, user, body, ReplyAuthor.REQUESTER, false, Kind.MESSAGE);
    AfterCommitLog.info(
        log,
        "General support request created: ticketId={}, accountId={}",
        ticket.getId(),
        owner.id());
    return buildTicketView(ticket, false);
  }

  @Transactional
  public Ticket requestDraftStorageRelease(HttpServletRequest request) {
    Owner owner = twoFactorAuthorization.owner(request);
    UserEntity user = requireCurrentTicketOwner(owner);
    if (!owner.verifiedContact()) {
      throw new AccessDeniedException("Verified current account required");
    }
    if (supportTicketRepository.openFor(
            owner.id(), Type.DRAFT_STORAGE_RELEASE, List.of(Status.OPEN, Status.IN_PROGRESS))
        != 0) {
      throw new DraftStorageRequestAlreadyOpen();
    }
    MessageProperties recipientTexts = accountSecurityMail.messagePropertiesForRecipient(user);
    SupportTicketEntity ticket =
        createTicket(
            user, Type.DRAFT_STORAGE_RELEASE, recipientTexts.getDraftStorageRequestSubject());
    appendTicketReply(
        ticket,
        user,
        recipientTexts.getDraftStorageRequestBody(),
        ReplyAuthor.REQUESTER,
        false,
        Kind.MESSAGE);
    AfterCommitLog.info(
        log,
        "Draft storage release requested: ticketId={}, accountId={}",
        ticket.getId(),
        owner.id());
    return buildTicketView(ticket, false);
  }

  public static final class DraftStorageRequestAlreadyOpen extends IllegalStateException {}

  private UserEntity requireCurrentTicketOwner(Owner owner) {
    UserEntity user = userRepository.findByIdForUpdate(owner.id()).orElseThrow();
    entityManager.refresh(user);
    if (!user.isEnabled() || !Objects.equals(user.getAccessVersion(), owner.accessVersion())) {
      throw new AccessDeniedException("Current account required");
    }
    return user;
  }

  private SupportTicketEntity createTicket(UserEntity user, Type type, String subject) {
    SupportTicketEntity ticket = new SupportTicketEntity();
    ticket.setOwner(user);
    ticket.setType(type);
    ticket.setSubject(subject);
    ticket.setCreatedAt(Instant.now());
    ticket.setUpdatedAt(ticket.getCreatedAt());
    ticket.setPublicUpdatedAt(ticket.getCreatedAt());
    supportTicketRepository.saveAndFlush(ticket);
    appendHistory(ticket, user, Kind.TICKET_CREATED, null, Status.OPEN);
    return ticket;
  }

  @Transactional(readOnly = true)
  public List<Reply> loadTicketConversation(
      HttpServletRequest httpRequest, Long id, boolean administration) {
    requireAccessibleTicketEntity(httpRequest, id, administration);
    return loadTicketConversation(id, administration);
  }

  @Transactional(readOnly = true)
  public boolean canReadReplyAttachment(HttpServletRequest request, Long replyId) {
    return isReplyAttachmentVisible(request, replyId);
  }

  private boolean isReplyAttachmentVisible(HttpServletRequest request, Long replyId) {
    SupportReplyEntity reply = supportReplyRepository.findById(replyId).orElse(null);
    if (reply == null) {
      return false;
    }
    Long ticketId = reply.getTicket().getId();
    if (!reply.isInternal()) {
      try {
        requireAccessibleTicketEntity(request, ticketId, false);
        return true;
      } catch (AccessDeniedException _) {
        // Berechtigte Administratoren lesen über den Administrationszugang weiter.
      }
    }
    try {
      requireAccessibleTicketEntity(request, ticketId, true);
      return true;
    } catch (AccessDeniedException _) {
      return false;
    }
  }

  @Transactional(readOnly = true)
  public List<Attachment> replyAttachments(HttpServletRequest request, Long replyId) {
    return isReplyAttachmentVisible(request, replyId)
        ? messageAttachmentService.replyAttachments(replyId)
        : List.of();
  }

  private List<Reply> loadTicketConversation(Long id, boolean administration) {
    return supportReplyRepository.visible(id, administration).stream()
        .map(reply ->
            new Reply(
                reply.getId(),
                reply.getBody(),
                reply.isInternal(),
                reply.getCreatedAt(),
                reply.isSupportAuthor() ? ReplyAuthor.SUPPORT : ReplyAuthor.REQUESTER,
                reply.getKind(),
                reply.getPreviousStatus(),
                reply.getNextStatus(),
                administration && reply.getAuthor() != null
                    ? new UserIdentity(
                        reply.getAuthor().getFirstName(),
                        reply.getAuthor().getLastName(),
                        reply.getAuthor().getEmail())
                    : null,
                reply.getBodyHtml()))
        .toList();
  }

  @Transactional
  public Ticket claimTicket(HttpServletRequest httpRequest, Long id, Long version) {
    TwoFactorAuthorization.Owner administrator = requireAdministrator(httpRequest);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    if (!ticket.getStatus().acceptsMessages()) {
      throw new AccessDeniedException("Closed ticket cannot be claimed");
    }
    if (ticket.getAssignee() != null && !ticket.getAssignee().getId().equals(administrator.id())) {
      throw new IllegalStateException("Ticket already assigned");
    }
    Status previousStatus = ticket.getStatus();
    ticket.setAssignee(userRepository.getReferenceById(administrator.id()));
    ticket.setStatus(Status.IN_PROGRESS);
    ticket.setUpdatedAt(Instant.now());
    ticket.setPublicUpdatedAt(ticket.getUpdatedAt());
    supportTicketRepository.saveAndFlush(ticket);
    if (previousStatus != ticket.getStatus()) {
      appendHistory(
          ticket, ticket.getAssignee(), Kind.STATUS_CHANGED, previousStatus, ticket.getStatus());
    }
    userNotificationService.retireTicketNotifications(
        ticketNumber(ticket.getId()), UserNotificationRelevance.TICKET_ASSIGNED);
    supportTicketBroadcaster.ticketChanged(ticket.getOwner().getId());
    return buildTicketView(ticket, true);
  }

  @Transactional
  public Ticket replyToTicket(
      HttpServletRequest httpRequest,
      Long id,
      Long version,
      String text,
      boolean internal,
      boolean administration) {
    return replyToTicket(
        httpRequest, id, version, new ReplyContent(text, false, null), internal, administration);
  }

  @Transactional
  public Ticket replyWithFormattedText(
      HttpServletRequest request,
      Long id,
      Long version,
      String html,
      boolean internal,
      boolean administration) {
    return replyToTicket(
        request, id, version, new ReplyContent(html, true, null), internal, administration);
  }

  @Transactional
  public Ticket replyWithFormattedText(
      HttpServletRequest request,
      Long id,
      Long version,
      String html,
      boolean internal,
      boolean administration,
      DraftAttachments draftAttachments) {
    return replyToTicket(
        request,
        id,
        version,
        new ReplyContent(html, true, draftAttachments),
        internal,
        administration);
  }

  private record ReplyContent(String text, boolean formatted, DraftAttachments attachments) {}

  private Ticket replyToTicket(
      HttpServletRequest httpRequest,
      Long id,
      Long version,
      ReplyContent replyContent,
      boolean internal,
      boolean administration) {
    TwoFactorAuthorization.Owner actor = twoFactorAuthorization.owner(httpRequest);
    requireAccessibleTicketEntity(httpRequest, id, administration);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    if (!ticket.getStatus().acceptsMessages() || !administration && internal) {
      throw new AccessDeniedException("Reply is not permitted");
    }
    if (administration) {
      requireAssignee(ticket, actor);
    }
    RichTextContent content =
        replyContent.formatted() ? RichTextContent.parse(replyContent.text()) : null;
    DraftAttachments draftAttachments = replyContent.attachments();
    SupportReplyEntity reply =
        appendTicketReply(
            ticket,
            userRepository.getReferenceById(actor.id()),
            ticketMessageText(
                httpRequest.getSession(false), replyContent.text(), content, draftAttachments),
            administration ? ReplyAuthor.SUPPORT : ReplyAuthor.REQUESTER,
            internal,
            Kind.MESSAGE,
            content == null ? null : content.html());
    if (draftAttachments != null) {
      messageAttachmentService.attachToReply(draftAttachments, reply.getId());
    }
    return buildTicketView(ticket, administration);
  }

  private String ticketMessageText(
      HttpSession session,
      String source,
      RichTextContent content,
      DraftAttachments draftAttachments) {
    if (content != null) {
      messageAttachmentService.validateSelection(
          session, draftAttachments, content.attachmentIds(), content.imageIds());
    }
    String text = content == null ? source : content.text();
    if (draftAttachments != null
        && !draftAttachments.attachments().isEmpty()
        && text != null
        && text.isBlank()) {
      return "";
    }
    return validateTicketMessageText(text, MESSAGE_LIMIT);
  }

  @Transactional
  public Ticket releaseDraftStorage(HttpServletRequest request, Long id, Long version) {
    Owner administrator = requireAdministrator(request);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    requireAssignee(ticket, administrator);
    if (ticket.getType() != Type.DRAFT_STORAGE_RELEASE
        || !ticket.getStatus().acceptsMessages()
        || ticket.getDraftStorageReleasedAt() != null) {
      throw new IllegalStateException("Draft storage release is not pending");
    }
    attachmentCleanupService.removeForTicket(ticket.getOwner().getId(), ticket.getId());
    ticket.setDraftStorageReleasedAt(Instant.now());
    ticket.setUpdatedAt(ticket.getDraftStorageReleasedAt());
    ticket.setPublicUpdatedAt(ticket.getUpdatedAt());
    supportTicketRepository.saveAndFlush(ticket);
    appendHistory(ticket, ticket.getAssignee(), Kind.DRAFT_STORAGE_RELEASED, null, null);
    supportTicketBroadcaster.ticketChanged(ticket.getOwner().getId());
    AfterCommitLog.info(
        log, "Draft storage released: ticketId={}, administratorId={}", id, administrator.id());
    return buildTicketView(ticket, true);
  }

  @Transactional
  public Ticket closeTicketAsAdministrator(HttpServletRequest httpRequest, Long id, Long version) {
    TwoFactorAuthorization.Owner actor = requireAdministrator(httpRequest);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    if (ticket.getStatus() == Status.CLOSED) {
      throw new AccessDeniedException("Ticket already closed");
    }
    if (ticket.getStatus() == Status.CLOSED_BY_REQUESTER && ticket.getAssignee() == null) {
      ticket.setAssignee(userRepository.getReferenceById(actor.id()));
    } else {
      requireAssignee(ticket, actor);
    }
    boolean release = ticket.getType() == Type.DRAFT_STORAGE_RELEASE;
    if (release
        && ticket.getDraftStorageReleasedAt() == null
        && ticket.getStatus().acceptsMessages()) {
      throw new IllegalStateException("Draft storage has not been released");
    }
    Ticket result = updateStatus(ticket, Status.CLOSED, true, actor.id());
    if (release && ticket.getDraftStorageReleasedAt() != null) {
      userNotificationService.recordDraftStorageReleased(ticketNumber(id), ticket.getOwner());
    }
    return result;
  }

  @Transactional
  public Ticket closeOwnTicket(HttpServletRequest httpRequest, Long id, Long version) {
    requireAccessibleTicketEntity(httpRequest, id, false);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    if (!ticket.getStatus().acceptsMessages()) {
      throw new AccessDeniedException("Ticket already closed");
    }
    Ticket result =
        updateStatus(ticket, Status.CLOSED_BY_REQUESTER, false, ticket.getOwner().getId());
    Long assignee = ticket.getAssignee() == null ? null : ticket.getAssignee().getId();
    userNotificationService.recordRequesterClosed(
        ticketNumber(id),
        ticket.getVersion(),
        supportTicketViewerRepository.requesterClosedRecipients(
            id, assignee, ticket.getOwner().getId()));
    return result;
  }

  private Ticket updateStatus(
      SupportTicketEntity ticket, Status status, boolean administration, Long actorId) {
    Status previousStatus = ticket.getStatus();
    ticket.setStatus(status);
    ticket.setUpdatedAt(Instant.now());
    ticket.setPublicUpdatedAt(ticket.getUpdatedAt());
    supportTicketRepository.saveAndFlush(ticket);
    appendHistory(
        ticket,
        userRepository.getReferenceById(actorId),
        Kind.STATUS_CHANGED,
        previousStatus,
        status);
    userNotificationService.retireTicketNotifications(
        ticketNumber(ticket.getId()),
        status == Status.CLOSED
            ? UserNotificationRelevance.TICKET_CLOSED
            : UserNotificationRelevance.REQUESTER_CLOSED);
    supportTicketBroadcaster.ticketChanged(ticket.getOwner().getId());
    return buildTicketView(ticket, administration);
  }

  @Transactional(readOnly = true)
  public void validateInstructionPreview(HttpServletRequest httpRequest, Long id) {
    SupportTicketEntity ticket = requireAccessibleTicketEntity(httpRequest, id, true);
    if (ticket.getType() != Type.RECOVERY
        || !ticket.getStatus().acceptsMessages()
        || instructionDelivery(ticket).blockReason(Instant.now()) != InstructionBlock.NONE) {
      throw new AccessDeniedException("Instruction delivery unavailable");
    }
  }

  @Transactional
  public Ticket sendTicketRecoveryInstructions(
      HttpServletRequest httpRequest, Long id, Long version) {
    TwoFactorAuthorization.Owner actor = requireAdministrator(httpRequest);
    SupportTicketEntity ticket = lockTicketEntityAtVersion(id, version);
    if (ticket.getType() != Type.RECOVERY) {
      throw new AccessDeniedException("Recovery instructions require a recovery ticket");
    }
    requireAssignee(ticket, actor);
    UserEntity recipient = ticket.getOwner();
    entityManager.refresh(recipient);
    if (instructionDelivery(ticket).blockReason(Instant.now()) != InstructionBlock.NONE
        || !ticket.getStatus().acceptsMessages()
        || !recipient.isEnabled()
        || recipient.isVerificationPending()) {
      throw new AccessDeniedException("Instruction delivery unavailable or already queued");
    }
    MessageProperties messageProperties =
        accountSecurityMail.messagePropertiesForRecipient(recipient);
    String body = messageProperties.getSupportRecoveryInstructions();
    if (!recipient.isDevelopmentAccount()) {
      Long instructionQueueId =
          emailQueueService.addAddressedNotification(
              recipient,
              recipient.getEmail(),
              messageProperties.getSupportRecoverySubject(),
              accountSecurityMail.render(
                  "two_factor",
                  recipient,
                  Map.of(
                      "TITLE",
                      messageProperties.getSupportRecoverySubject(),
                      "MESSAGE",
                      body,
                      "CODE",
                      "",
                      "NOTICE",
                      messageProperties.getSupportNoUnlock())));
      ticket.setInstructionEmailQueueId(instructionQueueId);
    }
    appendTicketReply(
        ticket,
        userRepository.getReferenceById(actor.id()),
        body,
        ReplyAuthor.SUPPORT,
        false,
        Kind.RECOVERY_INSTRUCTIONS);
    ticket.setInstructionSentAt(Instant.now());
    supportTicketRepository.saveAndFlush(ticket);
    if (recipient.isDevelopmentAccount()) {
      AfterCommitLog.info(log, "Recovery instructions recorded without email: ticketId={}", id);
    } else {
      AfterCommitLog.info(log, "Recovery instructions queued: ticketId={}", id);
    }
    return buildTicketView(ticket, true);
  }

  private SupportTicketEntity requireAccessibleTicketEntity(
      HttpServletRequest httpRequest, Long id, boolean administration) {
    TwoFactorAuthorization.Owner actor = twoFactorAuthorization.owner(httpRequest);
    if (administration) {
      requireAdministrator(httpRequest);
    }
    SupportTicketEntity ticket =
        supportTicketRepository
            .findById(id)
            .orElseThrow(() -> new AccessDeniedException(TICKET_UNAVAILABLE));
    requireTicketAccess(actor, ticket, administration);
    if (!administration && ticket.getType() != Type.RECOVERY) {
      twoFactorAuthorization.requireSession(httpRequest);
    }
    return ticket;
  }

  private void requireTicketAccess(
      Owner actor, SupportTicketEntity ticket, boolean administration) {
    if (!administration && !ticket.getOwner().getId().equals(actor.id())) {
      throw new AccessDeniedException("Own ticket required");
    }
  }

  private TwoFactorAuthorization.Owner requireAdministrator(HttpServletRequest httpRequest) {
    TwoFactorAuthorization.Owner owner = twoFactorAuthorization.owner(httpRequest);
    if (owner.roles().stream().noneMatch(de.derpeterson.app.model.enums.RoleType::isAdministrative)
        || !twoFactorAuthorization.administrationConfirmed(httpRequest)) {
      throw new AccessDeniedException("Fully authenticated administrator required");
    }
    return owner;
  }

  private SupportTicketEntity lockTicketEntityAtVersion(Long id, Long version) {
    SupportTicketEntity ticket = lockTicketEntity(id);
    if (!Objects.equals(ticket.getVersion(), version)) {
      throw new org.springframework.dao.OptimisticLockingFailureException("Ticket changed");
    }
    return ticket;
  }

  private SupportTicketEntity lockTicketEntity(Long id) {
    SupportTicketEntity ticket =
        supportTicketRepository
            .lock(id)
            .orElseThrow(() -> new AccessDeniedException(TICKET_UNAVAILABLE));
    entityManager.refresh(ticket);
    return ticket;
  }

  private void requireAssignee(SupportTicketEntity ticket, TwoFactorAuthorization.Owner actor) {
    if (ticket.getAssignee() == null || !ticket.getAssignee().getId().equals(actor.id())) {
      throw new AccessDeniedException("Claim the ticket first");
    }
  }

  private SupportReplyEntity appendTicketReply(
      SupportTicketEntity ticket,
      UserEntity author,
      String body,
      ReplyAuthor role,
      boolean internal,
      Kind kind) {
    return appendTicketReply(ticket, author, body, role, internal, kind, null);
  }

  private SupportReplyEntity appendTicketReply(
      SupportTicketEntity ticket,
      UserEntity author,
      String body,
      ReplyAuthor role,
      boolean internal,
      Kind kind,
      String bodyHtml) {
    if (supportReplyRepository.countFor(ticket.getId()) >= 50) {
      throw new IllegalStateException("Ticket conversation limit reached");
    }
    SupportReplyEntity reply = new SupportReplyEntity();
    reply.setTicket(ticket);
    reply.setAuthor(author);
    reply.setSupportAuthor(role == ReplyAuthor.SUPPORT);
    reply.setKind(kind);
    reply.setBody(body);
    reply.setBodyHtml(bodyHtml);
    reply.setInternal(internal);
    reply.setCreatedAt(Instant.now());
    supportReplyRepository.saveAndFlush(reply);
    ticket.setUpdatedAt(reply.getCreatedAt());
    if (!internal) {
      ticket.setPublicUpdatedAt(reply.getCreatedAt());
    }
    supportTicketRepository.saveAndFlush(ticket);
    supportTicketBroadcaster.ticketChanged(ticket.getOwner().getId());
    if (!internal) {
      Long assignee = ticket.getAssignee() == null ? null : ticket.getAssignee().getId();
      List<UserEntity> recipients =
          supportTicketViewerRepository.recipients(ticket.getId(), assignee, author.getId());
      if (!recipients.isEmpty()) {
        userNotificationService.recordSupportReply(
            ticketNumber(ticket.getId()), reply.getId(), recipients);
      }
    }
    return reply;
  }

  /** Verlaufsereignisse bleiben administrativ und zählen nicht als Nachrichten. */
  private void appendHistory(
      SupportTicketEntity ticket,
      UserEntity actor,
      Kind kind,
      Status previousStatus,
      Status nextStatus) {
    SupportReplyEntity event = new SupportReplyEntity();
    event.setTicket(ticket);
    event.setAuthor(actor);
    event.setSupportAuthor(!actor.getId().equals(ticket.getOwner().getId()));
    event.setKind(kind);
    event.setPreviousStatus(previousStatus);
    event.setNextStatus(nextStatus);
    // Der sichtbare Text entsteht beim Lesen aus den typisierten Zuständen in der aktuellen
    // Sprache.
    event.setBody("");
    event.setInternal(true);
    event.setCreatedAt(kind == Kind.TICKET_CREATED ? ticket.getCreatedAt() : ticket.getUpdatedAt());
    supportReplyRepository.saveAndFlush(event);
  }

  private InstructionDelivery instructionDelivery(SupportTicketEntity ticket) {
    Instant availableAt =
        ticket.getInstructionSentAt() == null
            ? null
            : ticket.getInstructionSentAt().plus(INSTRUCTION_COOLDOWN);
    boolean emailPending =
        !ticket.getOwner().isDevelopmentAccount()
            && emailQueueService.hasOpenEmail(ticket.getInstructionEmailQueueId());
    return new InstructionDelivery(availableAt, emailPending);
  }

  private Ticket buildTicketView(SupportTicketEntity ticket, boolean administration) {
    return buildTicketView(ticket, ticket.getUpdatedAt(), 0L, false, false, administration);
  }

  private Ticket buildTicketView(
      SupportTicketEntity ticket,
      Instant updatedAt,
      long unread,
      boolean subscribed,
      boolean allowed,
      boolean administration) {
    UserEntity assignee = ticket.getAssignee();
    UserIdentity assigneeIdentity = null;
    if (administration && assignee != null) {
      assigneeIdentity =
          new UserIdentity(assignee.getFirstName(), assignee.getLastName(), assignee.getEmail());
    }
    UserIdentity requesterIdentity = null;
    if (administration) {
      UserEntity requester = ticket.getOwner();
      requesterIdentity =
          new UserIdentity(requester.getFirstName(), requester.getLastName(), requester.getEmail());
    }
    return new Ticket(
        ticket.getId(),
        ticket.getVersion(),
        ticket.getSubject(),
        ticket.getType(),
        ticket.getStatus(),
        updatedAt,
        ticket.getCreatedAt(),
        ticket.getAssignee() == null ? null : ticket.getAssignee().getId(),
        assigneeIdentity,
        instructionDelivery(ticket),
        ticket.getOwner().isDevelopmentAccount(),
        unread,
        subscribed && allowed,
        allowed,
        requesterIdentity,
        ticket.getDraftStorageReleasedAt() != null);
  }

  private static String validateTicketMessageText(String text, int maximum) {
    if (text == null || text.isBlank() || text.length() > maximum) {
      throw new IllegalArgumentException("Support text length invalid");
    }
    return text.strip();
  }
}
