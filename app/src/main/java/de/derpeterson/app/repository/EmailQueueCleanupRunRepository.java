package de.derpeterson.app.repository;

import de.derpeterson.app.model.EmailQueueCleanupRunEntity;
import de.derpeterson.app.model.enums.EmailQueueCleanupStatus;
import java.time.LocalDateTime;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailQueueCleanupRunRepository
    extends JpaRepository<EmailQueueCleanupRunEntity, Long> {
  @Query(
      """
      select r from EmailQueueCleanupRunEntity r
      where r.finishedAt is not null and r.status in :statuses
        and (:finishedSince is null or r.finishedAt >= :finishedSince)
        and (:finishedBefore is null or r.finishedAt < :finishedBefore)
        and r.resolvedCount >= :minimumResolvedCount
      order by r.finishedAt desc, r.id desc
      """)
  Page<EmailQueueCleanupRunEntity> findHistory(
      @Param("finishedSince") @Nullable LocalDateTime finishedSince,
      @Param("finishedBefore") @Nullable LocalDateTime finishedBefore,
      @Param("statuses") Set<EmailQueueCleanupStatus> statuses,
      @Param("minimumResolvedCount") long minimumResolvedCount,
      Pageable pageable);

  @Modifying
  @Query(
      """
      delete from EmailQueueCleanupRunEntity r
      where r.finishedAt < :cutoff and r.status in ('COMPLETED', 'FAILED', 'PARTIAL')
        and r.id not in (select s.currentRunId from EmailQueueCleanupStateEntity s
          where s.currentRunId is not null)
      """)
  int deleteFinishedBefore(@Param("cutoff") LocalDateTime cutoffDateTime);
}
