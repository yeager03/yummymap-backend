package com.yeager.yummymap.service;

import com.yeager.yummymap.entity.User;

public interface EmailVerificationService {
    void createAndSend(User user, String userAgent, String ipAddress);

    void verifyOrThrow(String rawToken, String userAgent, String ipAddress);
}
