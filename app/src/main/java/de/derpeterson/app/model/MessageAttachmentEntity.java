package de.derpeterson.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Eine Datei in einem Entwurf oder an genau einer gesendeten Nachricht. */
@Entity
@Table(name = "message_attachments")
@Getter
@Setter
public class MessageAttachmentEntity {
  @Id private UUID id;

  private UUID draftId;
  private UUID draftSessionKey;
  private Long draftOwnerId;
  private Instant draftExpiresAt;
  private Long notificationId;
  private Long supportReplyId;

  @Column(nullable = false)
  private Instant createdAt;

  @Column(nullable = false, length = 16)
  private String mediaType;

  @Column(length = 160)
  private String description;

  @Column(length = 255)
  private String originalFilename;

  @Column(nullable = false)
  private int width;

  @Column(nullable = false)
  private int height;

  @Column(nullable = false)
  private int byteCount;

  @Lob
  @Column(name = "file_data", nullable = false)
  private byte[] fileData;

  public void finishDraft(Long notificationId, Long supportReplyId) {
    this.notificationId = notificationId;
    this.supportReplyId = supportReplyId;
    draftId = null;
    draftSessionKey = null;
    draftOwnerId = null;
    draftExpiresAt = null;
  }
}
