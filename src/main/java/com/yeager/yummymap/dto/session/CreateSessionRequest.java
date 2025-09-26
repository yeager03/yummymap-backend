package com.yeager.yummymap.dto.session;

import com.yeager.yummymap.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateSessionRequest {
    private User user;
    private String refreshJwt;
    private String jti;
    private Instant issuedAt;
    private Instant expiresAt;
    private String userAgent;
    private String ipAddress;
}
