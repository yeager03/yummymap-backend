package com.yeager.yummymap.scheduling;

import com.yeager.yummymap.model.enums.ActionStatus;
import com.yeager.yummymap.model.enums.TokenStatus;
import com.yeager.yummymap.repository.SessionRepository;
import com.yeager.yummymap.repository.UserActionTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthenticationCleanUp {
    private final SessionRepository sessionRepository;
    private final UserActionTokenRepository userActionTokenRepository;

    @Value("${security.cleanup.session-retention-days:30}")
    private Long sessionRetentionDays;

    @Value("${security.cleanup.token-retention-days:14}")
    private Long tokenRetentionDays;

    @Value("${security.cleanup.batch-size:500}")
    private Integer batchSize;

    @Scheduled(cron = "${security.cleanup.mark-expired-cron:0 */10 * * * *}")
    @Transactional
    public void markExpiredSessions() {
        int n = sessionRepository.updateStatusBefore(Instant.now(), TokenStatus.ACTIVE, TokenStatus.EXPIRED);

        if (n > 0) {
            log.info("Cleanup: marked {} sessions as EXPIRED", n);
        }
    }

    @Scheduled(cron = "${security.cleanup.delete-sessions-cron:0 */15 * * * *}")
    @Transactional
    public void deleteOldInactiveSessions() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(sessionRetentionDays));
        List<String> inactive = List.of(
                TokenStatus.REVOKED.name(),
                TokenStatus.EXPIRED.name(),
                TokenStatus.REUSED.name()
        );

        int total = 0;
        int affected;

        do {
            affected = sessionRepository.deleteStaleByStatusesBeforeLimit(inactive, cutoff, batchSize);
            total += affected;
        } while (affected == batchSize);

        if (total > 0) {
            log.info("Cleanup: deleted {} old inactive sessions (cutoff {})", total, cutoff);
        }
    }

    @Scheduled(cron = "${security.cleanup.expire-uats-cron:0 */10 * * * *}")
    @Transactional
    public void expirePendingUserActionTokens() {
        int n = userActionTokenRepository.updateStatusBefore(Instant.now(), ActionStatus.EXPIRED, ActionStatus.PENDING);

        if (n > 0) {
            log.info("Cleanup: expired {} pending user_action_tokens", n);
        }
    }

    @Scheduled(cron = "${security.cleanup.delete-uats-cron:0 */15 * * * *}")
    @Transactional
    public void deleteOldUserActionTokens() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(tokenRetentionDays));
        List<String> inactive = List.of(
                ActionStatus.USED.name(),
                ActionStatus.EXPIRED.name(),
                ActionStatus.REVOKED.name()
        );

        int total = 0;
        int affected;

        do {
            affected = userActionTokenRepository.deleteStaleByStatusesBeforeLimit(inactive, cutoff, batchSize);
            total += affected;
        } while (affected == batchSize);

        if (total > 0) {
            log.info("Cleanup: deleted {} old user_action_tokens (cutoff {})", total, cutoff);
        }
    }
}
