package de.derpeterson.app.repository;

import de.derpeterson.app.model.MessageImageEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MessageImageRepository extends JpaRepository<MessageImageEntity, UUID> {
  String ATTACHMENT_COLUMNS =
      "i.id as id, i.description as description, i.width as width, i.height as height";

  interface AttachmentRow {
    UUID getId();

    String getDescription();

    int getWidth();

    int getHeight();
  }

  interface Location {
    UUID getDraftSessionKey();

    Long getDraftOwnerId();

    Instant getDraftExpiresAt();

    Long getNotificationId();

    Long getSupportReplyId();
  }

  @Query(
      """
      select i.draftSessionKey as draftSessionKey, i.draftOwnerId as draftOwnerId,
        i.draftExpiresAt as draftExpiresAt, i.notificationId as notificationId,
        i.supportReplyId as supportReplyId
      from MessageImageEntity i where i.id = :id
      """)
  Optional<Location> location(UUID id);

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageImageEntity i where i.draftId = :draft and i.draftOwnerId = :owner"
          + " and i.draftSessionKey = :sessionKey and i.draftExpiresAt > :now"
          + " order by i.createdAt, i.id")
  List<AttachmentRow> draftAttachments(UUID draft, Long owner, UUID sessionKey, Instant now);

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageImageEntity i where i.notificationId = :id order by i.createdAt, i.id")
  List<AttachmentRow> notificationAttachments(Long id);

  @Query(
      "select "
          + ATTACHMENT_COLUMNS
          + " from MessageImageEntity i where i.supportReplyId = :id order by i.createdAt, i.id")
  List<AttachmentRow> replyAttachments(Long id);

  @Query(
      """
      select coalesce(sum(i.byteCount), 0) from MessageImageEntity i
      where i.draftOwnerId = :owner and i.draftExpiresAt > :now
      """)
  long activeDraftBytes(Long owner, Instant now);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select i from MessageImageEntity i
      where i.draftId = :draft and i.draftOwnerId = :owner and i.draftSessionKey = :sessionKey
        and i.draftExpiresAt > :now and i.id in :ids
      """)
  List<MessageImageEntity> lockDraftImages(
      UUID draft, Long owner, UUID sessionKey, Instant now, Collection<UUID> ids);

  @Modifying
  @Query(
      """
      delete from MessageImageEntity i
      where i.draftId = :draft and i.draftOwnerId = :owner and i.draftSessionKey = :sessionKey
      """)
  void deleteDraft(UUID draft, Long owner, UUID sessionKey);

  @Modifying
  @Query("delete from MessageImageEntity i where i.draftExpiresAt <= :now")
  int removeExpiredDraftImages(Instant now);
}
