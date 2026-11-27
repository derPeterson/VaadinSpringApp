package de.derpeterson.app.repository;

import de.derpeterson.app.model.MessageAttachmentEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MessageAttachmentRepository extends JpaRepository<MessageAttachmentEntity, UUID> {
  String ATTACHMENT_COLUMNS =
      "i.id as id, i.description as description, i.width as width, i.height as height,"
          + " i.originalFilename as originalFilename, i.byteCount as byteCount, i.createdAt as createdAt,"
          + " i.mediaType as mediaType";

  interface AttachmentRow {
    UUID getId();

    String getDescription();

    int getWidth();

    int getHeight();

    String getOriginalFilename();

    int getByteCount();

    Instant getCreatedAt();

    String getMediaType();
  }

  interface DraftUsage {
    long getDraftAttachmentCount();

    long getDraftBytes();

    long getAccountBytes();
  }

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageAttachmentEntity i where i.draftId = :draft and i.draftOwnerId = :owner"
          + " and i.draftSessionKey = :sessionKey and i.draftExpiresAt > :now"
          + " order by i.createdAt, i.id")
  List<AttachmentRow> draftAttachments(UUID draft, Long owner, UUID sessionKey, Instant now);

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageAttachmentEntity i where i.notificationId = :id order by i.createdAt, i.id")
  List<AttachmentRow> notificationAttachments(Long id);

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageAttachmentEntity i where i.supportReplyId = :id order by i.createdAt, i.id")
  List<AttachmentRow> replyAttachments(Long id);

  @Query(
      """
      select coalesce(sum(case when i.draftId = :draft then 1L else 0L end), 0L)
          as draftAttachmentCount,
        coalesce(sum(case when i.draftId = :draft then i.byteCount else 0 end), 0L)
          as draftBytes,
        coalesce(sum(i.byteCount), 0L) as accountBytes
      from MessageAttachmentEntity i
      where i.draftOwnerId = :owner and i.draftExpiresAt > :now
      """)
  DraftUsage activeDraftUsage(UUID draft, Long owner, Instant now);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select i from MessageAttachmentEntity i
      where i.draftId = :draft and i.draftOwnerId = :owner and i.draftSessionKey = :sessionKey
        and i.draftExpiresAt > :now and i.id in :ids
      """)
  List<MessageAttachmentEntity> lockDraftAttachments(
      UUID draft, Long owner, UUID sessionKey, Instant now, Collection<UUID> ids);

  @Modifying
  @Query(
      """
      delete from MessageAttachmentEntity i
      where i.draftId = :draft and i.draftOwnerId = :owner and i.draftSessionKey = :sessionKey
      """)
  void deleteDraft(UUID draft, Long owner, UUID sessionKey);

  @Query(
      """
      select distinct i.draftOwnerId from MessageAttachmentEntity i
      where i.draftId is not null and i.createdAt < :started
        and (:force = true or i.draftExpiresAt <= :started)
      order by i.draftOwnerId
      """)
  List<Long> cleanupCandidateOwners(Instant started, boolean force);

  interface CleanupUsage {
    long getAttachmentCount();

    long getStoredBytes();
  }

  @Query(
      """
      select count(i) as attachmentCount, coalesce(sum(i.byteCount), 0) as storedBytes
      from MessageAttachmentEntity i
      where i.draftOwnerId = :owner and i.createdAt < :started
        and (:force = true or i.draftExpiresAt <= :started)
      """)
  CleanupUsage cleanupUsage(Long owner, Instant started, boolean force);

  @Modifying
  @Query(
      """
      delete from MessageAttachmentEntity i
      where i.draftOwnerId = :owner and i.createdAt < :started
        and (:force = true or i.draftExpiresAt <= :started)
      """)
  void deleteCleanupCandidates(Long owner, Instant started, boolean force);

  @Modifying
  @Query("delete from MessageAttachmentEntity i where i.draftId is not null")
  void removeUnpublishedAttachments();
}
