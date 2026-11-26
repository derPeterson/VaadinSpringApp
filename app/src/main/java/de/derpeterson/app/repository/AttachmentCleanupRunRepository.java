package de.derpeterson.app.repository;

import de.derpeterson.app.model.AttachmentCleanupRun;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AttachmentCleanupRunRepository extends JpaRepository<AttachmentCleanupRun, Long> {
  Optional<AttachmentCleanupRun> findFirstByTriggerTypeOrderByStartedAtDescIdDesc(
      AttachmentCleanupRun.Trigger triggerType);

  @Modifying
  @Query("delete from AttachmentCleanupRun r where r.startedAt < :cutoff")
  void deleteByStartedAtBefore(Instant cutoff);
}
