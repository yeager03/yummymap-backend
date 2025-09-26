package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.session.CreateSessionRequest;
import com.yeager.yummymap.entity.Session;
import com.yeager.yummymap.model.enums.TokenStatus;

import java.util.List;
import java.util.Optional;

public interface SessionService {
    Session createSession(CreateSessionRequest dto);

    Optional<Session> findByJti(String jti);

    Optional<Session> lockByJti(String jti);

    List<Session> findAllByUserIdAndStatus(Long userId, TokenStatus status);

    List<Session> findAllActiveByUserId(Long userId);

    void markAsRevoked(Session session);

    void markAsReused(Session session);

    void markAsExpired(Session session);

    void replaceSession(Session oldSession, Session newSession);

    int revokeAllActiveByUserId(Long userId);

    void touchLastUsed(Session session);

    boolean matchesRefreshToken(Session session, String presentedRefreshJwt);
}
