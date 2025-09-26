package com.yeager.yummymap.dto.authentication;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenPair {
    private String accessToken;
    private String refreshToken;
    private Long accessExpiresInSeconds;
    private Integer refreshMaxAgeSeconds;
}
