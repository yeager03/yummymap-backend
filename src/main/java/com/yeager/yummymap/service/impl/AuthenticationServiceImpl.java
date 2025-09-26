package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.authentication.ResendVerificationRequest;
import com.yeager.yummymap.dto.authentication.SignInRequest;
import com.yeager.yummymap.dto.authentication.SignUpRequest;
import com.yeager.yummymap.dto.authentication.TokenPair;
import com.yeager.yummymap.dto.session.CreateSessionRequest;
import com.yeager.yummymap.entity.Session;
import com.yeager.yummymap.entity.User;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ConflictException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.exception.UnauthorizedException;
import com.yeager.yummymap.service.EmailVerificationService;
import com.yeager.yummymap.model.enums.Role;
import com.yeager.yummymap.model.enums.TokenStatus;
import com.yeager.yummymap.repository.UserRepository;
import com.yeager.yummymap.security.jwt.JwtIssue;
import com.yeager.yummymap.security.jwt.JwtService;
import com.yeager.yummymap.service.AuthenticationService;
import com.yeager.yummymap.service.SessionService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final EmailVerificationService emailVerificationService;

    @Override
    @Transactional
    public void signUp(SignUpRequest dto, String userAgent, String ipAddress) {
        String normalizedEmail = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("Пользователь с такой электронной почтой уже существует.");
        }

        User user = new User();

        user.setFirstName(capitalize(dto.getFirstName().trim()));
        user.setLastName(capitalize(dto.getLastName().trim()));
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.USER);

        userRepository.save(user);

        emailVerificationService.createAndSend(user, userAgent, ipAddress);
    }

    @Override
    @Transactional
    public TokenPair signIn(SignInRequest dto, String userAgent, String ipAddress) {
        String normalizedEmail = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Неверная электронная почта или пароль. Пожалуйста, проверьте свои данные и попробуйте снова."));

        String password = dto.getPassword();

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new UnauthorizedException("Неверная электронная почта или пароль. Пожалуйста, проверьте свои данные и попробуйте снова.");
        }

        if (user.getEmailVerifiedAt() == null) {
            throw new UnauthorizedException("Пожалуйста, подтвердите вашу электронную почту.");
        }

        JwtIssue jwtIssueAccess = jwtService.generateAccessToken(user);

        UUID jti = UUID.randomUUID();
        JwtIssue jwtIssueRefresh = jwtService.generateRefreshToken(user, jti);

        CreateSessionRequest sessionRequest = new CreateSessionRequest();

        sessionRequest.setUser(user);
        sessionRequest.setRefreshJwt(jwtIssueRefresh.getToken());
        sessionRequest.setJti(jti.toString());
        sessionRequest.setIssuedAt(Instant.now());
        sessionRequest.setExpiresAt(jwtIssueRefresh.getExpiresAt());
        sessionRequest.setUserAgent(userAgent);
        sessionRequest.setIpAddress(ipAddress);

        sessionService.createSession(sessionRequest);

        int refreshMaxAge = toMaxAgeSeconds(jwtIssueRefresh.getExpiresAt());

        TokenPair tokenPair = new TokenPair();

        tokenPair.setAccessToken(jwtIssueAccess.getToken());
        tokenPair.setRefreshToken(jwtIssueRefresh.getToken());
        tokenPair.setAccessExpiresInSeconds(jwtIssueAccess.getExpiresInSeconds());
        tokenPair.setRefreshMaxAgeSeconds(refreshMaxAge);

        return tokenPair;
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenPair refreshTokens(String cookieRefreshToken, String userAgent, String ipAddress) {
        Jws<Claims> jws;

        try {
            jws = jwtService.parseAndValidate(cookieRefreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException("Недействительный или истёкший refresh-токен.");
        }

        if (!jwtService.isRefresh(jws)) {
            throw new UnauthorizedException("Некорректный тип токена.");
        }

        Long userId = jwtService.getUserId(jws);
        String jti = jwtService.getJti(jws);
        Short version = jwtService.getVersion(jws);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Пользователь не найден или неактивен."));

        if (!Objects.equals(user.getAuthenticationVersion(), version)) {
            sessionService.revokeAllActiveByUserId(userId);

            throw new UnauthorizedException("Сессия устарела. Выполните вход заново.");
        }

        Session session = sessionService.lockByJti(jti)
                .orElseThrow(() -> {
                    sessionService.revokeAllActiveByUserId(userId);

                    return new UnauthorizedException("Сессия не найдена или уже отозвана.");
                });

        boolean tokenMatches = sessionService.matchesRefreshToken(session, cookieRefreshToken);

        if (session.getStatus() != TokenStatus.ACTIVE) {
            if (tokenMatches) {
                sessionService.markAsReused(session);

                sessionService.revokeAllActiveByUserId(userId);
            }

            throw new UnauthorizedException("Сессия недействительна.");
        }

        if (!tokenMatches) {
            sessionService.markAsReused(session);
            sessionService.revokeAllActiveByUserId(userId);

            throw new UnauthorizedException("Обнаружено повторное использование токена. Выполните вход заново.");
        }

        if (session.getExpiresAt().isBefore(Instant.now())) {
            sessionService.markAsExpired(session);

            throw new UnauthorizedException("Сессия истекла.");
        }

        JwtIssue newJwtIssueAccess = jwtService.generateAccessToken(user);

        UUID newJti = UUID.randomUUID();
        JwtIssue newJwtIssueRefresh = jwtService.generateRefreshToken(user, newJti);

        CreateSessionRequest sessionRequest = new CreateSessionRequest();

        sessionRequest.setUser(user);
        sessionRequest.setRefreshJwt(newJwtIssueRefresh.getToken());
        sessionRequest.setJti(newJti.toString());
        sessionRequest.setIssuedAt(Instant.now());
        sessionRequest.setExpiresAt(newJwtIssueRefresh.getExpiresAt());
        sessionRequest.setUserAgent(userAgent);
        sessionRequest.setIpAddress(ipAddress);

        Session newSession = sessionService.createSession(sessionRequest);
        sessionService.replaceSession(session, newSession);

        sessionService.touchLastUsed(newSession);

        int refreshMaxAge = toMaxAgeSeconds(newJwtIssueRefresh.getExpiresAt());

        TokenPair tokenPair = new TokenPair();

        tokenPair.setAccessToken(newJwtIssueAccess.getToken());
        tokenPair.setRefreshToken(newJwtIssueRefresh.getToken());
        tokenPair.setAccessExpiresInSeconds(newJwtIssueAccess.getExpiresInSeconds());
        tokenPair.setRefreshMaxAgeSeconds(refreshMaxAge);

        return tokenPair;
    }

    @Override
    @Transactional
    public void logout(String cookieRefreshToken) {
        Jws<Claims> jws;

        try {
            jws = jwtService.parseAndValidate(cookieRefreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException("Недействительный или истёкший refresh-токен.");
        }

        if (!jwtService.isRefresh(jws)) {
            throw new UnauthorizedException("Некорректный тип токена.");
        }

        Long userId = jwtService.getUserId(jws);
        String jti = jwtService.getJti(jws);

        Optional<Session> optional = sessionService.lockByJti(jti);

        if (optional.isEmpty()) {
            return;
        }

        Session session = optional.get();

        if (!sessionService.matchesRefreshToken(session, cookieRefreshToken)) {
            sessionService.markAsReused(session);
            sessionService.revokeAllActiveByUserId(userId);

            return;
        }

        if (session.getStatus() == TokenStatus.ACTIVE) {
            sessionService.markAsRevoked(session);
        }
    }

    @Override
    @Transactional
    public void logoutAll(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Пользователь не найден или неактивен."));

        short current = Optional.ofNullable(user.getAuthenticationVersion()).orElse((short) 0);
        user.setAuthenticationVersion((short) (current + 1));

        sessionService.revokeAllActiveByUserId(userId);
    }

    @Override
    @Transactional
    public void verifyEmail(String token, String userAgent, String ipAddress) {
        emailVerificationService.verifyOrThrow(token, userAgent, ipAddress);
    }

    @Override
    @Transactional
    public void resendVerification(ResendVerificationRequest dto, String userAgent, String ipAddress) {
        String normalizedEmail = dto.getEmail().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new NotFoundException("Пользователь с такой электронной почтой не найден."));

        if (user.getEmailVerifiedAt() != null) {
            throw new BadRequestException("Эта электронная почта уже подтверждена.");
        }

        emailVerificationService.createAndSend(user, userAgent, ipAddress);
    }

    private String capitalize(String input) {
        return input.substring(0, 1).toUpperCase(Locale.ROOT) + input.substring(1).toLowerCase(Locale.ROOT);
    }

    private int toMaxAgeSeconds(Instant exp) {
        long sec = Duration.between(Instant.now(), exp).getSeconds() - 60;

        if (sec < 0) {
            sec = 0;
        }

        return (int) Math.min(sec, Integer.MAX_VALUE);
    }
}
