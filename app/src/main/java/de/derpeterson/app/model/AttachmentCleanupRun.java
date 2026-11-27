package de.derpeterson.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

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

  public record Outcome(boolean successful, long removedCount, long releasedBytes) {}

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Instant startedAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private Trigger triggerType;

  private Integer selectedAccounts;
  @Lob private String selectedAccountIds;
  private Long targetAccountId;
  private Long ticketId;
  private boolean forced;
  private boolean successful;
  private long removedCount;
  private long releasedBytes;

  public AttachmentCleanupRun(
      Instant startedAt,
      Trigger triggerType,
      @Nullable Set<Long> scope,
      @Nullable Long ticketId,
      boolean forced,
      Outcome outcome) {
    this.startedAt = startedAt;
    this.triggerType = triggerType;
    if (scope != null) {
      selectedAccounts = scope.size();
      selectedAccountIds =
          scope.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
      targetAccountId = scope.size() == 1 ? scope.iterator().next() : null;
    }
    this.ticketId = ticketId;
    this.forced = forced;
    this.successful = outcome.successful();
    this.removedCount = outcome.removedCount();
    this.releasedBytes = outcome.releasedBytes();
  }

  public List<Long> selectedAccountIds() {
    // Die gespeicherte Auswahl besteht aus kommaseparierten Konto-IDs.
    return selectedAccountIds == null || selectedAccountIds.isEmpty()
        ? List.of()
        : Arrays.stream(selectedAccountIds.split(",")).map(Long::valueOf).toList();
  }
}
