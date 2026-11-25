package de.derpeterson.app.service;

import de.derpeterson.app.config.ImageUploadLimits;
import de.derpeterson.app.helper.text.MessageImageLink;
import de.derpeterson.app.model.MessageImageEntity;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.repository.MessageImageRepository;
import de.derpeterson.app.repository.MessageImageRepository.AttachmentRow;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MessageImageService {
  public static final int DESCRIPTION_LIMIT = MessageImageLink.DESCRIPTION_LIMIT;
  private static final int FILENAME_LIMIT = 255;
  private static final long DRAFT_BYTES_PER_ACCOUNT = 20L * 1024 * 1024;
  private static final Duration DRAFT_LIFETIME = Duration.ofHours(24);
  private static final String SESSION_KEY = MessageImageService.class.getName() + ".sessionKey";

  private final MessageImageRepository messageImageRepository;
  private final UserRepository userRepository;
  private final MessageImageProcessor messageImageProcessor;
  private final TwoFactorAuthorization twoFactorAuthorization;
  private final ConfigService configService;
  private final Semaphore imageDecoders = new Semaphore(2);

  public record Attachment(
      UUID id,
      String description,
      int width,
      int height,
      String originalFilename,
      int byteCount,
      Instant createdAt)
      implements Serializable {}

  public record Draft(UUID id, Long ownerId, UUID sessionKey) implements Serializable {}

  public record DraftImages(Draft draft, List<Attachment> attachments) implements Serializable {
    public DraftImages {
      attachments = List.copyOf(attachments);
    }

    public Set<UUID> ids() {
      return attachments.stream().map(Attachment::id).collect(Collectors.toUnmodifiableSet());
    }
  }

  public enum Problem {
    FULL,
    QUOTA,
    UNAVAILABLE,
    DESCRIPTION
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
      throw new AccessDeniedException("Message image session unavailable");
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

  public int uploadLimit() {
    ConfigEntry limit = ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB;
    return ImageUploadLimits.bytes(configService.getString(limit), limit);
  }

  public int maximumAttachmentCount() {
    return ImageUploadLimits.messageImageCount(
        configService.getString(ConfigEntry.MESSAGE_IMAGE_MAX_COUNT));
  }

  @Transactional
  public Attachment upload(
      HttpServletRequest request, Draft draft, InputStream stream, String originalFilename)
      throws IOException {
    requireDraftSession(request.getSession(false), draft);
    if (!imageDecoders.tryAcquire()) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    MessageImageProcessor.Image image;
    try {
      image = messageImageProcessor.normalize(stream, uploadLimit());
    } finally {
      imageDecoders.release();
    }
    lockAccount(draft.ownerId());
    requireDraftSession(request.getSession(false), draft);

    Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    int maximumAttachmentCount = maximumAttachmentCount();
    if (maximumAttachmentCount > 0
        && draftAttachments(draft, now).size() >= maximumAttachmentCount) {
      throw new Rejected(Problem.FULL);
    }
    if (messageImageRepository.activeDraftBytes(draft.ownerId(), now) + image.bytes().length
        > DRAFT_BYTES_PER_ACCOUNT) {
      throw new Rejected(Problem.QUOTA);
    }

    MessageImageEntity attachment = new MessageImageEntity();
    attachment.setId(UUID.randomUUID());
    attachment.setDraftId(draft.id());
    attachment.setDraftOwnerId(draft.ownerId());
    attachment.setDraftSessionKey(draft.sessionKey());
    attachment.setDraftExpiresAt(now.plus(DRAFT_LIFETIME));
    attachment.setCreatedAt(now);
    attachment.setOriginalFilename(displayFilename(originalFilename));
    attachment.setMediaType(image.mediaType());
    attachment.setWidth(image.width());
    attachment.setHeight(image.height());
    attachment.setByteCount(image.bytes().length);
    attachment.setImage(image.bytes());
    messageImageRepository.saveAndFlush(attachment);
    return attachment(attachment);
  }

  private static String displayFilename(String originalFilename) {
    if (originalFilename == null) {
      return null;
    }
    int lastSeparator =
        Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
    // Nur der Dateiname bleibt erhalten. Steuerzeichen können Anzeigen und Download-Header
    // verfälschen.
    String filename =
        originalFilename.substring(lastSeparator + 1).replaceAll("\\p{C}", "").strip();
    if (filename.isEmpty() || filename.equals(".") || filename.equals("..")) {
      return null;
    }
    if (filename.length() > FILENAME_LIMIT) {
      int endIndex =
          Character.isHighSurrogate(filename.charAt(FILENAME_LIMIT - 1))
              ? FILENAME_LIMIT - 1
              : FILENAME_LIMIT;
      filename = filename.substring(0, endIndex);
    }
    return filename;
  }

  @Transactional(readOnly = true)
  public List<Attachment> draftAttachments(HttpSession session, Draft draft) {
    requireDraftSession(session, draft);
    return draftAttachments(draft, Instant.now());
  }

  @Transactional(readOnly = true)
  public void validateSelection(HttpSession session, DraftImages selection, Set<UUID> inlineIds) {
    if (selection == null) {
      if (!inlineIds.isEmpty()) {
        throw new Rejected(Problem.UNAVAILABLE);
      }
      return;
    }
    List<Attachment> current = draftAttachments(session, selection.draft());
    if (!current.equals(selection.attachments()) || !selection.ids().containsAll(inlineIds)) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
  }

  @Transactional(readOnly = true)
  public List<Attachment> notificationAttachments(Long notificationId) {
    return messageImageRepository.notificationAttachments(notificationId).stream()
        .map(MessageImageService::attachment)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<Attachment> replyAttachments(Long replyId) {
    return messageImageRepository.replyAttachments(replyId).stream()
        .map(MessageImageService::attachment)
        .toList();
  }

  private List<Attachment> draftAttachments(Draft draft, Instant now) {
    return messageImageRepository
        .draftAttachments(draft.id(), draft.ownerId(), draft.sessionKey(), now)
        .stream()
        .map(MessageImageService::attachment)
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
    MessageImageEntity image = lockImages(draft, Set.of(id)).getFirst();
    image.setDescription(value.isEmpty() ? null : value);
    return attachment(image);
  }

  @Transactional
  public void remove(HttpSession session, Draft draft, UUID id) {
    requireDraftSession(session, draft);
    lockAccount(draft.ownerId());
    MessageImageEntity image = lockImages(draft, Set.of(id)).getFirst();
    messageImageRepository.delete(image);
  }

  @Transactional
  public void discard(HttpSession session, Draft draft) {
    requireDraftSession(session, draft);
    lockAccount(draft.ownerId());
    messageImageRepository.deleteDraft(draft.id(), draft.ownerId(), draft.sessionKey());
  }

  @Transactional
  public void attachToNotification(DraftImages selection, Long notificationId) {
    finish(selection, Objects.requireNonNull(notificationId), null);
  }

  @Transactional
  public void attachToReply(DraftImages selection, Long replyId) {
    finish(selection, null, Objects.requireNonNull(replyId));
  }

  private void finish(DraftImages selection, Long notificationId, Long replyId) {
    Draft draft = selection.draft();
    lockAccount(draft.ownerId());
    if (!draftAttachments(draft, Instant.now()).equals(selection.attachments())) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    for (MessageImageEntity image : lockImages(draft, selection.ids())) {
      image.finishDraft(notificationId, replyId);
    }
    // Die übernommenen Bilder müssen vor der Sammellöschung am Elternobjekt hängen.
    messageImageRepository.flush();
    messageImageRepository.deleteDraft(draft.id(), draft.ownerId(), draft.sessionKey());
  }

  private List<MessageImageEntity> lockImages(Draft draft, Set<UUID> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    List<MessageImageEntity> images =
        messageImageRepository.lockDraftImages(
            draft.id(), draft.ownerId(), draft.sessionKey(), Instant.now(), ids);
    if (images.size() != ids.size()) {
      throw new Rejected(Problem.UNAVAILABLE);
    }
    return images;
  }

  private void lockAccount(Long ownerId) {
    userRepository.findByIdForUpdate(ownerId).orElseThrow(() -> new Rejected(Problem.UNAVAILABLE));
  }

  @Transactional
  @Scheduled(fixedDelayString = "PT1H")
  public void removeExpiredDraftImages() {
    messageImageRepository.removeExpiredDraftImages(Instant.now());
  }

  private static Attachment attachment(MessageImageEntity image) {
    return new Attachment(
        image.getId(),
        image.getDescription(),
        image.getWidth(),
        image.getHeight(),
        image.getOriginalFilename(),
        image.getByteCount(),
        image.getCreatedAt());
  }

  static Attachment attachment(AttachmentRow image) {
    return new Attachment(
        image.getId(),
        image.getDescription(),
        image.getWidth(),
        image.getHeight(),
        image.getOriginalFilename(),
        image.getByteCount(),
        image.getCreatedAt());
  }
}
