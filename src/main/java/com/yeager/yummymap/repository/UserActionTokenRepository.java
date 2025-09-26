package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.UserActionToken;
import com.yeager.yummymap.model.enums.ActionStatus;
import com.yeager.yummymap.model.enums.ActionType;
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
public interface UserActionTokenRepository extends JpaRepository<UserActionToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM UserActionToken t
            WHERE t.jti = :jti
            """)
    Optional<UserActionToken> lockByJti(@Param("jti") String jti);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserActionToken t
            SET t.status = :newStatus
            WHERE t.user.userId = :userId
              AND t.type = :type
              AND t.status = :currentStatus
            """)
    int updateStatusByUserIdAndTypeAndCurrentStatus(
            @Param("userId") Long userId,
            @Param("type") ActionType type,
            @Param("newStatus") ActionStatus newStatus,
            @Param("currentStatus") ActionStatus currentStatus
    );

    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN TRUE ELSE FALSE END
            FROM UserActionToken t
            WHERE t.user.userId = :userId
              AND t.type = :type
              AND t.issuedAt > :since
            """)
    boolean existsByUserIdAndTypeAndIssuedAtAfter(
            @Param("userId") Long userId,
            @Param("type") ActionType type,
            @Param("since") Instant since
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserActionToken t
            SET t.status = :to
            WHERE t.status = :from
              AND t.expiresAt < :cutoff
            """)
    int updateStatusBefore(
            @Param("cutoff") Instant cutoff,
            @Param("from") ActionStatus from,
            @Param("to") ActionStatus to
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            DELETE
            FROM user_action_tokens
            WHERE status IN (:statuses)
              AND expires_at < :cutoff
            LIMIT :limit
            """, nativeQuery = true)
    int deleteStaleByStatusesBeforeLimit(
            @Param("statuses") List<String> statuses,
            @Param("cutoff") Instant cutoff,
            @Param("limit") Integer limit
    );
}
