package com.yeager.yummymap.security.token;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Component
public class EmailVerificationTokenCodec {
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private final SecureRandom secureRandom = new SecureRandom();

    public GeneratedToken generate() {
        String jti = UUID.randomUUID().toString();
        byte[] secret = new byte[32];
        secureRandom.nextBytes(secret);
        String token = jti + "." + B64.encodeToString(secret);

        return new GeneratedToken(jti, token);
    }

    public ParsedToken parse(String rawToken) {
        int dot = rawToken.indexOf('.');
        if (dot <= 0 || dot == rawToken.length() - 1) {
            throw new IllegalArgumentException("Некорректный формат токена");
        }
        String jti = rawToken.substring(0, dot);

        return new ParsedToken(jti, rawToken);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeneratedToken {
        private String jti;
        private String rawToken;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParsedToken {
        private String jti;
        private String rawToken;
    }
}
