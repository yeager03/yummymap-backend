package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.session.CreateSessionRequest;
import com.yeager.yummymap.entity.Session;
import com.yeager.yummymap.model.enums.TokenStatus;
import com.yeager.yummymap.model.enums.TokenType;
import com.yeager.yummymap.repository.SessionRepository;
import com.yeager.yummymap.security.token.TokenHashService;
import com.yeager.yummymap.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {
    private final SessionRepository sessionRepository;
    private final TokenHashService tokenHashService;

    @Override
    @Transactional
    public Session createSession(CreateSessionRequest dto) {
        Session session = new Session();

        session.setUser(dto.getUser());
        session.setType(TokenType.REFRESH);
        session.setJti(dto.getJti());
        session.setTokenHash(tokenHashService.hash(dto.getRefreshJwt()));
        session.setStatus(TokenStatus.ACTIVE);
        session.setIssuedAt(dto.getIssuedAt());
        session.setExpiresAt(dto.getExpiresAt());
        session.setUserAgent(dto.getUserAgent());
        session.setIpAddress(dto.getIpAddress());

        return sessionRepository.save(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Session> findByJti(String jti) {
        return sessionRepository.findByJti(jti);
    }

    @Override
    @Transactional
    public Optional<Session> lockByJti(String jti) {
        return sessionRepository.lockByJti(jti);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Session> findAllByUserIdAndStatus(Long userId, TokenStatus status) {
        return sessionRepository.findAllByUserIdAndStatus(userId, status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Session> findAllActiveByUserId(Long userId) {
        return sessionRepository.findAllByUserIdAndStatus(userId, TokenStatus.ACTIVE);
    }

    @Override
    @Transactional
    public void markAsRevoked(Session session) {
        session.setStatus(TokenStatus.REVOKED);

        sessionRepository.save(session);
    }

    @Override
    @Transactional
    public void markAsReused(Session session) {
        session.setStatus(TokenStatus.REUSED);

        sessionRepository.save(session);
    }

    @Override
    @Transactional
    public void markAsExpired(Session session) {
        session.setStatus(TokenStatus.EXPIRED);

        sessionRepository.save(session);
    }

    @Override
    @Transactional
    public void replaceSession(Session oldSession, Session newSession) {
        if (newSession.getSessionId() == null) {
            newSession = sessionRepository.saveAndFlush(newSession);
        }

        oldSession.setStatus(TokenStatus.REVOKED);
        oldSession.setReplacedBy(newSession.getSessionId());

        sessionRepository.save(oldSession);
    }

    @Override
    @Transactional
    public int revokeAllActiveByUserId(Long userId) {
        return sessionRepository.updateStatusByUserIdAndCurrentStatus(userId, TokenStatus.REVOKED, TokenStatus.ACTIVE);
    }

    @Override
    @Transactional
    public void touchLastUsed(Session session) {
        session.setLastUsedAt(Instant.now());

        sessionRepository.save(session);
    }

    @Override
    public boolean matchesRefreshToken(Session session, String presentedRefreshJwt) {
        return tokenHashService.matches(presentedRefreshJwt, session.getTokenHash());
    }
}
