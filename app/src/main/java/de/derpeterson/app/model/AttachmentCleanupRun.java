package de.derpeterson.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "attachment_cleanup_runs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AttachmentCleanupRun {
  public enum Trigger {
    AUTOMATIC,
    MANUAL,
    REQUEST
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Instant startedAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private Trigger triggerType;

  private Integer selectedAccounts;
  private Long targetAccountId;
  private Long ticketId;
  private boolean forced;
  private boolean successful;
  private long removedCount;
  private long releasedBytes;

  public AttachmentCleanupRun(
      Instant startedAt,
      Trigger triggerType,
      Integer selectedAccounts,
      Long targetAccountId,
      Long ticketId,
      boolean forced,
      boolean successful,
      long removedCount,
      long releasedBytes) {
    this.startedAt = startedAt;
    this.triggerType = triggerType;
    this.selectedAccounts = selectedAccounts;
    this.targetAccountId = targetAccountId;
    this.ticketId = ticketId;
    this.forced = forced;
    this.successful = successful;
    this.removedCount = removedCount;
    this.releasedBytes = releasedBytes;
  }
}
