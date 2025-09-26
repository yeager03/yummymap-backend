package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.api.ApiMessageResponse;
import com.yeager.yummymap.dto.authentication.*;
import com.yeager.yummymap.exception.UnauthorizedException;
import com.yeager.yummymap.security.authentication.CustomUserDetails;
import com.yeager.yummymap.service.AuthenticationService;
import com.yeager.yummymap.util.CookieUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/authentication")
@RequiredArgsConstructor
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    @PostMapping("/sign-up")
    public ResponseEntity<ApiMessageResponse> signUp(@Valid @RequestBody SignUpRequest dto, HttpServletRequest request) {
        String userAgent = Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown");
        String ipAddress = clientIp(request);

        authenticationService.signUp(dto, userAgent, ipAddress);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiMessageResponse("На вашу электронную почту отправлено письмо с подтверждением регистрации."));
    }

    @PostMapping("/sign-in")
    public ResponseEntity<AuthenticationResponse> signIn(@Valid @RequestBody SignInRequest dto, HttpServletRequest request, HttpServletResponse response) {
        System.out.println("request.getContextPath(): " + request.getContextPath());

        String userAgent = Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown");
        String ipAddress = clientIp(request);

        TokenPair tokenPair = authenticationService.signIn(dto, userAgent, ipAddress);

        String refreshToken = tokenPair.getRefreshToken();
        int maxAge = tokenPair.getRefreshMaxAgeSeconds();
        String path = request.getContextPath() + "/authentication";
        String sameSite = "Lax";

        CookieUtil.setRefreshCookie(request, response, refreshToken, maxAge, path, sameSite);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new AuthenticationResponse(tokenPair.getAccessToken(), tokenPair.getAccessExpiresInSeconds()));
    }

    @PostMapping("/refresh-tokens")
    public ResponseEntity<AuthenticationResponse> refreshTokens(HttpServletRequest request, HttpServletResponse response) {
        String cookieRefreshToken = CookieUtil.readRefreshCookie(request)
                .orElseThrow(() -> new UnauthorizedException("Отсутствует refresh-токен. Выполните вход."));

        String userAgent = Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown");
        String ipAddress = clientIp(request);

        TokenPair tokenPair = authenticationService.refreshTokens(cookieRefreshToken, userAgent, ipAddress);

        String refreshToken = tokenPair.getRefreshToken();
        int maxAge = tokenPair.getRefreshMaxAgeSeconds();
        String path = request.getContextPath() + "/authentication";
        String sameSite = "Lax";

        CookieUtil.setRefreshCookie(request, response, refreshToken, maxAge, path, sameSite);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new AuthenticationResponse(tokenPair.getAccessToken(), tokenPair.getAccessExpiresInSeconds()));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiMessageResponse> logout(HttpServletRequest request, HttpServletResponse response) {
        String cookieRefreshToken = CookieUtil.readRefreshCookie(request)
                .orElseThrow(() -> new UnauthorizedException("Отсутствует refresh-токен. Выполните вход."));

        authenticationService.logout(cookieRefreshToken);

        CookieUtil.clearRefreshCookie(request, response, request.getContextPath() + "/authentication", "Lax");

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("Вы вышли из системы."));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiMessageResponse> logoutAll(@AuthenticationPrincipal CustomUserDetails principal, HttpServletRequest request, HttpServletResponse response
    ) {
        if (principal == null) {
            throw new UnauthorizedException("Требуется аутентификация.");
        }

        Long userId = principal.getUser().getUserId();

        authenticationService.logoutAll(userId);

        CookieUtil.clearRefreshCookie(request, response, request.getContextPath() + "/authentication", "Lax");

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("Все ваши сессии завершены на всех устройствах."));
    }


    @GetMapping("/verify-email")
    public ResponseEntity<ApiMessageResponse> verifyEmail(@RequestParam("token") String token, HttpServletRequest request) {
        String userAgent = Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown");
        String ipAddress = clientIp(request);

        authenticationService.verifyEmail(token, userAgent, ipAddress);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("Ваша электронная почта успешно подтверждена."));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<ApiMessageResponse> resendVerification(@Valid @RequestBody ResendVerificationRequest dto, HttpServletRequest request) {
        String userAgent = Optional.ofNullable(request.getHeader("User-Agent")).orElse("unknown");
        String ipAddress = clientIp(request);

        authenticationService.resendVerification(dto, userAgent, ipAddress);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("На вашу электронную почту отправлено новое письмо с подтверждением."));
    }

    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");

        if (xff != null && !xff.isBlank()) {
            int comma = xff.indexOf(',');
            return comma > 0 ? xff.substring(0, comma).trim() : xff.trim();
        }

        String xri = request.getHeader("X-Real-IP");

        return (xri != null && !xri.isBlank()) ? xri : request.getRemoteAddr();
    }
}
