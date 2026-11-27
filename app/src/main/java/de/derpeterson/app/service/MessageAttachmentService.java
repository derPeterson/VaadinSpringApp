package de.derpeterson.app.service;

import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.model.MessageAttachmentEntity;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.repository.MessageAttachmentRepository;
import de.derpeterson.app.repository.MessageAttachmentRepository.AttachmentRow;
import de.derpeterson.app.repository.MessageAttachmentRepository.DraftUsage;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
import de.derpeterson.app.websocket.DraftAttachmentsBroadcaster;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MessageAttachmentService {
  public static final int DESCRIPTION_LIMIT = MessageAttachmentLink.DESCRIPTION_LIMIT;
  private static final int FILENAME_LIMIT = 255;
  private static final String SESSION_KEY =
      MessageAttachmentService.class.getName() + ".sessionKey";

  private final MessageAttachmentRepository messageAttachmentRepository;
  private final UserRepository userRepository;
  private final MessageImageProcessor messageImageProcessor;
  private final TwoFactorAuthorization twoFactorAuthorization;
  private final ConfigService configService;
  private final DraftAttachmentsBroadcaster draftAttachmentsBroadcaster;
  private final Semaphore imageDecoders = new Semaphore(2);

  public record Attachment(
      UUID id,
      String description,
      int width,
      int height,
      String originalFilename,
      int byteCount,
      Instant createdAt,
      String mediaType)
      implements Serializable {
    public boolean isImage() {
      return mediaType.startsWith("image/");
    }
  }

  public record Draft(UUID id, Long ownerId, UUID sessionKey) implements Serializable {}

  public record DraftAttachments(Draft draft, List<Attachment> attachments)
      implements Serializable {
    public DraftAttachments {
      attachments = List.copyOf(attachments);
    }

    public Set<UUID> ids() {
      return attachments.stream().map(Attachment::id).collect(Collectors.toUnmodifiableSet());
    }
  }

  public enum Problem {
    FULL,
    QUOTA,
    OPEN_DRAFT_LIMIT,
    UNAVAILABLE,
    DESCRIPTION,
    INVALID_FILE,
    FILE_TOO_LARGE,
    IMAGE_TOO_LARGE
  }

  public static final class Rejected extends IllegalArgumentException {
    private final Problem problem;

    public Rejected(Problem problem) {
      super(problem.name());
      this.problem = problem;
    }

    public Problem problem() {
      return problem;
    }
  }

  public Draft startDraft(HttpServletRequest request) {
    Long ownerId = twoFactorAuthorization.owner(request).id();
    HttpSession session = request.getSession(false);
    if (session == null) {
      throw new AccessDeniedException("Message attachment session unavailable");
    }
    synchronized (session) {
      UUID sessionKey = (UUID) session.getAttribute(SESSION_KEY);
      if (sessionKey == null) {
        sessionKey = UUID.randomUUID();
        session.setAttribute(SESSION_KEY, sessionKey);
      }
      return new Draft(UUID.randomUUID(), ownerId, sessionKey);
    }
  }

  public boolean belongsToSession(HttpSession session, Long ownerId, UUID sessionKey) {
    return session != null
        && ownerId.equals(twoFactorAuthorization.owner(session).id())
        && sessionKey.equals(session.getAttribute(SESSION_KEY));
  }

  public void requireDraftSession(HttpSession session, Draft draft) {
    if (!belongsToSession(session, draft.ownerId(), draft.sessionKey())) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
  }

  public int imageUploadLimit() {
    ConfigEntry limit = ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB;
    return UploadLimits.bytes(configService.getString(limit), limit);
  }

  public int fileUploadLimit() {
    ConfigEntry limit = ConfigEntry.MESSAGE_FILE_UPLOAD_MB;
    return UploadLimits.bytes(configService.getString(limit), limit);
  }

  public int uploadLimit() {
    return Math.max(imageUploadLimit(), fileUploadLimit());
  }

  public int maximumAttachmentCount() {
    return UploadLimits.attachmentCount(
        configService.getString(ConfigEntry.MESSAGE_IMAGE_MAX_COUNT));
  }

  public int maximumOpenDraftCount() {
    return UploadLimits.openDraftCount(
        configService.getString(ConfigEntry.MESSAGE_ATTACHMENT_OPEN_DRAFTS));
  }

  public Registration onCleanup(Long ownerId, Runnable refreshDraft) {
    return draftAttachmentsBroadcaster.register(accounts -> {
      if (accounts.contains(ownerId)) {
        refreshDraft.run();
      }
    });
  }

  public Registration onUploadLimitsChanged(Runnable refreshLimits) {
    return draftAttachmentsBroadcaster.registerLimitChanges(refreshLimits);
  }

  @Transactional
  public Attachment upload(
      HttpServletRequest request, Draft draft, InputStream stream, String originalFilename)
      throws IOException {
    requireDraftSession(request.getSession(false), draft);
    String filename = basename(originalFilename);
    int fileLimitBytes = fileUploadLimit();
    MessageAttachmentEntity attachment = readAttachment(stream, filename, fileLimitBytes);
    lockAccount(draft.ownerId());
    requireDraftSession(request.getSession(false), draft);

    Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    requireDraftCapacity(draft, now, attachment.getByteCount(), fileLimitBytes);

    attachment.setId(UUID.randomUUID());
    attachment.setDraftId(draft.id());
    attachment.setDraftOwnerId(draft.ownerId());
    attachment.setDraftSessionKey(draft.sessionKey());
    ConfigEntry retention = ConfigEntry.ATTACHMENT_CLEANUP_MINIMUM_AGE;
    attachment.setDraftExpiresAt(
        now.plus(
            Duration.parse(configService.getString(retention, retention.getDefaultValueString()))));
    attachment.setCreatedAt(now);
    attachment.setOriginalFilename(displayFilename(filename));
    messageAttachmentRepository.saveAndFlush(attachment);
    return attachment(attachment);
  }

  private void requireDraftCapacity(Draft draft, Instant now, int newBytes, int fileLimitBytes) {
    int attachmentLimit = maximumAttachmentCount();
    int openDraftLimit = maximumOpenDraftCount();
    List<DraftUsage> accountDrafts =
        messageAttachmentRepository.activeDraftUsage(draft.ownerId(), now);
    DraftUsage currentDraft =
        accountDrafts.stream()
            .filter(usage -> usage.getDraftId().equals(draft.id()))
            .findFirst()
            .orElse(null);
    if (currentDraft != null && currentDraft.getAttachmentCount() >= attachmentLimit) {
      throw new Rejected(Problem.FULL);
    }
    if (currentDraft == null && accountDrafts.size() >= openDraftLimit) {
      throw new Rejected(Problem.OPEN_DRAFT_LIMIT);
    }

    long draftBudgetBytes = (long) Math.max(imageUploadLimit(), fileLimitBytes) * attachmentLimit;
    long currentDraftBytes = currentDraft == null ? 0 : currentDraft.getStoredBytes();
    long accountBytes = accountDrafts.stream().mapToLong(DraftUsage::getStoredBytes).sum();
    if (currentDraftBytes + newBytes > draftBudgetBytes
        || accountBytes + newBytes > draftBudgetBytes * openDraftLimit) {
      throw new Rejected(Problem.QUOTA);
    }
  }

  private MessageAttachmentEntity readAttachment(
      InputStream stream, String filename, int fileLimitBytes) throws IOException {
    MessageAttachmentEntity attachment = new MessageAttachmentEntity();
    MessageFileUpload fileType = MessageFileUpload.fromFilename(filename);
    byte[] bytes;
    if (fileType != null) {
      bytes = fileType.read(stream, fileLimitBytes);
      attachment.setMediaType(fileType.mediaType());
    } else {
      MessageImageProcessor.Image image = normalizeImage(stream);
      bytes = image.bytes();
      attachment.setMediaType(image.mediaType());
      attachment.setWidth(image.width());
      attachment.setHeight(image.height());
    }
    attachment.setFileData(bytes);
    attachment.setByteCount(bytes.length);
    return attachment;
  }

  private MessageImageProcessor.Image normalizeImage(InputStream stream) throws IOException {
    if (!imageDecoders.tryAcquire()) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    try {
      return messageImageProcessor.normalize(stream, imageUploadLimit());
    } finally {
      imageDecoders.release();
    }
  }

  private static String basename(String originalFilename) {
    if (originalFilename == null) {
      return null;
    }
    int lastSeparator =
        Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
    // Nur der Dateiname bleibt erhalten. Steuerzeichen können Anzeigen und Download-Header
    // verfälschen.
    String filename =
        originalFilename.substring(lastSeparator + 1).replaceAll("\\p{C}", "").strip();
    return filename.isEmpty() || filename.equals(".") || filename.equals("..") ? null : filename;
  }

  private static String displayFilename(String filename) {
    if (filename == null || filename.length() <= FILENAME_LIMIT) {
      return filename;
    }
    int dot = filename.lastIndexOf('.');
    String extension = dot > filename.length() - 12 ? filename.substring(dot) : "";
    int endIndex = FILENAME_LIMIT - extension.length();
    if (Character.isHighSurrogate(filename.charAt(endIndex - 1))) {
      endIndex--;
    }
    return filename.substring(0, endIndex) + extension;
  }

  @Transactional(readOnly = true)
  public List<Attachment> draftAttachments(HttpSession session, Draft draft) {
    requireDraftSession(session, draft);
    return draftAttachments(draft, Instant.now());
  }

  @Transactional(readOnly = true)
  public DraftAttachments resumeDraft(HttpSession session, Draft currentDraft, UUID retainedId) {
    requireDraftSession(session, currentDraft);
    Draft retainedDraft = new Draft(retainedId, currentDraft.ownerId(), currentDraft.sessionKey());
    return new DraftAttachments(retainedDraft, draftAttachments(retainedDraft, Instant.now()));
  }

  @Transactional(readOnly = true)
  public boolean hasDraftCapacity(HttpSession session, Draft draft) {
    requireDraftSession(session, draft);
    try {
      requireDraftCapacity(draft, Instant.now(), 1, fileUploadLimit());
      return true;
    } catch (Rejected _) {
      return false;
    }
  }

  @Transactional(readOnly = true)
  public void validateSelection(
      HttpSession session,
      DraftAttachments selection,
      Set<UUID> attachmentIds,
      Set<UUID> imageIds) {
    if (selection == null) {
      if (!attachmentIds.isEmpty()) {
        throw new Rejected(Problem.UNAVAILABLE);
      }
      return;
    }
    List<Attachment> current = draftAttachments(session, selection.draft());
    if (!current.equals(selection.attachments())
        || !selection.ids().containsAll(attachmentIds)
        || current.stream().anyMatch(item -> imageIds.contains(item.id()) && !item.isImage())) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
  }

  @Transactional(readOnly = true)
  public List<Attachment> notificationAttachments(Long notificationId) {
    return messageAttachmentRepository.notificationAttachments(notificationId).stream()
        .map(MessageAttachmentService::attachment)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<Attachment> replyAttachments(Long replyId) {
    return messageAttachmentRepository.replyAttachments(replyId).stream()
        .map(MessageAttachmentService::attachment)
        .toList();
  }

  private List<Attachment> draftAttachments(Draft draft, Instant now) {
    return messageAttachmentRepository
        .draftAttachments(draft.id(), draft.ownerId(), draft.sessionKey(), now)
        .stream()
        .map(MessageAttachmentService::attachment)
        .toList();
  }

  @Transactional
  public Attachment describe(HttpSession session, Draft draft, UUID id, String description) {
    requireDraftSession(session, draft);
    String value = Objects.requireNonNullElse(description, "").strip();
    if (value.length() > DESCRIPTION_LIMIT) {
      throw new Rejected(Problem.DESCRIPTION);
    }
    lockAccount(draft.ownerId());
    MessageAttachmentEntity attachment = lockAttachments(draft, Set.of(id)).getFirst();
    attachment.setDescription(value.isEmpty() ? null : value);
    return attachment(attachment);
  }

  @Transactional
  public void remove(HttpSession session, Draft draft, UUID id) {
    requireDraftSession(session, draft);
    lockAccount(draft.ownerId());
    MessageAttachmentEntity attachment = lockAttachments(draft, Set.of(id)).getFirst();
    messageAttachmentRepository.delete(attachment);
    draftAttachmentsBroadcaster.afterChange(Set.of(draft.ownerId()));
  }

  @Transactional
  public void discard(HttpSession session, Draft draft) {
    requireDraftSession(session, draft);
    lockAccount(draft.ownerId());
    messageAttachmentRepository.deleteDraft(draft.id(), draft.ownerId(), draft.sessionKey());
    draftAttachmentsBroadcaster.afterChange(Set.of(draft.ownerId()));
  }

  @Transactional
  public void attachToNotification(DraftAttachments selection, Long notificationId) {
    finish(selection, Objects.requireNonNull(notificationId), null);
  }

  @Transactional
  public void attachToReply(DraftAttachments selection, Long replyId) {
    finish(selection, null, Objects.requireNonNull(replyId));
  }

  private void finish(DraftAttachments selection, Long notificationId, Long replyId) {
    Draft draft = selection.draft();
    lockAccount(draft.ownerId());
    if (!draftAttachments(draft, Instant.now()).equals(selection.attachments())) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    for (MessageAttachmentEntity attachment : lockAttachments(draft, selection.ids())) {
      attachment.finishDraft(notificationId, replyId);
    }
    // Vor der Sammellöschung müssen übernommene Anhänge am Elternobjekt hängen.
    messageAttachmentRepository.flush();
    messageAttachmentRepository.deleteDraft(draft.id(), draft.ownerId(), draft.sessionKey());
    draftAttachmentsBroadcaster.afterChange(Set.of(draft.ownerId()));
  }

  private List<MessageAttachmentEntity> lockAttachments(Draft draft, Set<UUID> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    List<MessageAttachmentEntity> attachments =
        messageAttachmentRepository.lockDraftAttachments(
            draft.id(), draft.ownerId(), draft.sessionKey(), Instant.now(), ids);
    if (attachments.size() != ids.size()) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    return attachments;
  }

  private void lockAccount(Long ownerId) {
    userRepository.findByIdForUpdate(ownerId).orElseThrow(() -> new Rejected(Problem.UNAVAILABLE));
  }

  /** Beim Start dieser Instanz existiert die Oberfläche der früheren Entwürfe nicht mehr. */
  @Transactional
  public void removePreviousRunDrafts() {
    messageAttachmentRepository.removeUnpublishedAttachments();
  }

  private static Attachment attachment(MessageAttachmentEntity item) {
    return new Attachment(
        item.getId(),
        item.getDescription(),
        item.getWidth(),
        item.getHeight(),
        item.getOriginalFilename(),
        item.getByteCount(),
        item.getCreatedAt(),
        item.getMediaType());
  }

  private static Attachment attachment(AttachmentRow item) {
    return new Attachment(
        item.getId(),
        item.getDescription(),
        item.getWidth(),
        item.getHeight(),
        item.getOriginalFilename(),
        item.getByteCount(),
        item.getCreatedAt(),
        item.getMediaType());
  }
}
