package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.entity.User;
import com.yeager.yummymap.entity.UserActionToken;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ConflictException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.mail.EmailTemplateRenderer;
import com.yeager.yummymap.mail.MailSender;
import com.yeager.yummymap.security.token.EmailVerificationTokenCodec;
import com.yeager.yummymap.model.enums.ActionStatus;
import com.yeager.yummymap.model.enums.ActionType;
import com.yeager.yummymap.repository.UserActionTokenRepository;
import com.yeager.yummymap.repository.UserRepository;
import com.yeager.yummymap.security.token.TokenHashService;
import com.yeager.yummymap.service.EmailVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmailVerificationServiceImpl implements EmailVerificationService {
    @Value("${security.email-verification.ttl-minutes:10}")
    private Integer ttlMinutes;

    @Value("${security.email-verification.resend-min-interval:1}")
    private Integer minInterval;

    @Value("${app.backend-url}")
    private String backendUrl;

    @Value("${app.project-name}")
    private String projectName;

    private final UserActionTokenRepository userActionTokenRepository;
    private final UserRepository userRepository;
    private final TokenHashService tokenHashService;
    private final EmailVerificationTokenCodec verificationTokenCodec;
    private final MailSender mailSender;
    private final EmailTemplateRenderer templateRenderer;

    @Override
    @Transactional
    public void createAndSend(User user, String userAgent, String ipAddress) {
        Instant since = Instant.now().minus(minInterval, ChronoUnit.MINUTES);

        if (userActionTokenRepository.existsByUserIdAndTypeAndIssuedAtAfter(user.getUserId(), ActionType.VERIFY_EMAIL, since)) {
            return;
        }

        userActionTokenRepository.updateStatusByUserIdAndTypeAndCurrentStatus(user.getUserId(), ActionType.VERIFY_EMAIL, ActionStatus.REVOKED, ActionStatus.PENDING);

        EmailVerificationTokenCodec.GeneratedToken generatedToken = verificationTokenCodec.generate();
        Instant now = Instant.now();

        UserActionToken userActionToken = new UserActionToken();

        userActionToken.setUser(user);
        userActionToken.setType(ActionType.VERIFY_EMAIL);
        userActionToken.setJti(generatedToken.getJti());
        userActionToken.setTokenHash(tokenHashService.hash(generatedToken.getRawToken()));
        userActionToken.setStatus(ActionStatus.PENDING);
        userActionToken.setIssuedAt(now);
        userActionToken.setExpiresAt(now.plus(ttlMinutes, ChronoUnit.MINUTES));
        userActionToken.setIpAddress(ipAddress);
        userActionToken.setUserAgent(userAgent);

        userActionTokenRepository.save(userActionToken);

        String link = backendUrl + "/authentication/verify-email?token=" + generatedToken.getRawToken();
        String html = templateRenderer.render("mail/verify-email", Map.of(
                "projectName", projectName,
                "link", link,
                "ttlMinutes", ttlMinutes
        ));

        mailSender.sendHtml(user.getEmail(), "Подтверждение почты", html);
    }

    @Override
    @Transactional(noRollbackFor = NotFoundException.class)
    public void verifyOrThrow(String rawToken, String userAgent, String ipAddress) {
        final EmailVerificationTokenCodec.ParsedToken parsed;

        try {
            parsed = verificationTokenCodec.parse(rawToken);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Некорректная ссылка подтверждения.");
        }

        Optional<UserActionToken> optional = userActionTokenRepository.lockByJti(parsed.getJti());

        if (optional.isEmpty()) {
            throw new NotFoundException("Ссылка недействительна. Запросите новую.");
        }

        UserActionToken userActionToken = optional.get();

        if (userActionToken.getType() != ActionType.VERIFY_EMAIL) {
            throw new NotFoundException("Ссылка недействительна. Запросите новую.");
        }

        if (userActionToken.getStatus() != ActionStatus.PENDING) {
            if (userActionToken.getStatus() == ActionStatus.USED) {
                throw new ConflictException("Ссылка уже была использована.");
            }

            throw new NotFoundException("Ссылка недействительна. Запросите новую.");
        }

        Instant now = Instant.now();

        if (userActionToken.getExpiresAt().isBefore(now) || userActionToken.getExpiresAt().equals(now)) {
            userActionToken.setStatus(ActionStatus.EXPIRED);
            userActionTokenRepository.save(userActionToken);

            throw new NotFoundException("Ссылка устарела. Запросите новую.");
        }

        if (!tokenHashService.matches(parsed.getRawToken(), userActionToken.getTokenHash())) {
            throw new BadRequestException("Некорректная ссылка подтверждения.");
        }

        userActionToken.setStatus(ActionStatus.USED);
        userActionToken.setConsumedAt(now);

        userActionTokenRepository.save(userActionToken);

        User user = userActionToken.getUser();

        if (user.getEmailVerifiedAt() == null) {
            user.setEmailVerifiedAt(now);

            userRepository.save(user);
        }
    }
}
