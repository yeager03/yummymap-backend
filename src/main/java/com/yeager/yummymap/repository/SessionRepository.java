package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Session;
import com.yeager.yummymap.model.enums.TokenStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {
    Optional<Session> findByJti(String jti);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM Session s
            WHERE s.jti = :jti
            """)
    Optional<Session> lockByJti(@Param("jti") String jti);

    @Query("""
            SELECT s
            FROM Session s
            WHERE s.user.userId = :userId
              AND s.status = :status
            """)
    List<Session> findAllByUserIdAndStatus(@Param("userId") Long userId, @Param("status") TokenStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Session s
            SET s.status = :newStatus
            WHERE s.user.userId = :userId
              AND s.status = :currentStatus
            """)
    int updateStatusByUserIdAndCurrentStatus(
            @Param("userId") Long userId,
            @Param("newStatus") TokenStatus newStatus,
            @Param("currentStatus") TokenStatus currentStatus
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Session s
            SET s.status = :to
            WHERE s.status = :from
              AND s.expiresAt < :cutoff
            """)
    int updateStatusBefore(
            @Param("cutoff") Instant cutoff,
            @Param("from") TokenStatus from,
            @Param("to") TokenStatus to
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            DELETE
            FROM sessions
            WHERE status IN (:statuses)
              AND (expires_at < :cutoff OR (last_used_at IS NOT NULL AND last_used_at < :cutoff))
            LIMIT :limit
            """, nativeQuery = true)
    int deleteStaleByStatusesBeforeLimit(
            @Param("statuses") List<String> statuses,
            @Param("cutoff") Instant cutoff,
            @Param("limit") Integer limit
    );
}
