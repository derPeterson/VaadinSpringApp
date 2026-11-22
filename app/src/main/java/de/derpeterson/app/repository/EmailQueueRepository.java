package de.derpeterson.app.repository;

import de.derpeterson.app.model.EmailQueueEntity;
import de.derpeterson.app.model.UserEntity;
import de.derpeterson.app.model.enums.EmailStatus;
import de.derpeterson.app.model.enums.EmailType;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface EmailQueueRepository extends JpaRepository<EmailQueueEntity, Long> {

  interface EmailStatusCount {
    EmailStatus getStatus();

    long getEntryCount();
  }

  @Query(
      """
      select e.status as status, count(e) as entryCount
      from EmailQueueEntity e where e.status in :statuses group by e.status
      """)
  List<EmailStatusCount> countEmailsByStatus(List<EmailStatus> statuses);

  @Query(
      "SELECT e FROM EmailQueueEntity e WHERE e.status = 'PENDING' "
          + "AND (e.lastRetryAt IS NULL OR e.lastRetryAt <= :retryCutoff) ORDER BY e.createdAt, e.id")
  List<EmailQueueEntity> findPendingEmails(LocalDateTime retryCutoff, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT e FROM EmailQueueEntity e WHERE e.id = :id")
  Optional<EmailQueueEntity> lockById(Long id);

  @Query(
      "select e.id from EmailQueueEntity e where e.status = 'IN_PROGRESS' "
          + "and e.processingStartedAt <= :cutoff and e.id > :cursor and e.id <= :highWater order by e.id")
  List<Long> findUnresolvedWindowIds(
      LocalDateTime cutoff, long cursor, long highWater, Pageable pageable);

  @Query(
      "select coalesce(max(e.id), 0) from EmailQueueEntity e "
          + "where e.status = 'IN_PROGRESS' and e.processingStartedAt <= :cutoff")
  long maximumUnresolvedIdBefore(LocalDateTime cutoff);

  @Query(
      "select count(e) > 0 from EmailQueueEntity e where e.userEntity = :userEntity and e.emailType = :emailType and e.status in :statuses and (e.recipient is null or e.recipient = e.userEntity.email)")
  boolean existsOpenEmailForCurrentAddress(
      UserEntity userEntity, EmailType emailType, Collection<EmailStatus> statuses);

  boolean existsByIdAndStatusIn(Long id, Collection<EmailStatus> statuses);

  void deleteByUserEntityAndEmailTypeAndStatus(
      UserEntity userEntity, EmailType emailType, EmailStatus emailStatus);

  int deleteByStatusAndCreatedAtBefore(EmailStatus status, LocalDateTime date);

  int deleteByStatusAndLastRetryAtBefore(EmailStatus status, LocalDateTime date);
}
