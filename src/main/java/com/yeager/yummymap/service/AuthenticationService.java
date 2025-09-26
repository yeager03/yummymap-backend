package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.authentication.ResendVerificationRequest;
import com.yeager.yummymap.dto.authentication.SignInRequest;
import com.yeager.yummymap.dto.authentication.SignUpRequest;
import com.yeager.yummymap.dto.authentication.TokenPair;

public interface AuthenticationService {
    void signUp(SignUpRequest dto, String userAgent, String ipAddress);

    TokenPair signIn(SignInRequest dto, String userAgent, String ipAddress);

    TokenPair refreshTokens(String cookieRefreshToken, String userAgent, String ipAddress);

    void logout(String cookieRefreshToken);

    void logoutAll(Long userId);

    void verifyEmail(String token, String userAgent, String ipAddress);

    void resendVerification(ResendVerificationRequest dto, String userAgent, String ipAddress);
}
