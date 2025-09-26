package com.yeager.yummymap.security.jwt;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtIssue {
    private String token;
    private Instant expiresAt;
    private Long expiresInSeconds;
}
