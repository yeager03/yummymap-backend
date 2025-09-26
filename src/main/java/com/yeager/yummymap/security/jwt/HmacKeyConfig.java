package com.yeager.yummymap.security.jwt;

import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import lombok.Getter;

import javax.crypto.SecretKey;
import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "security.jwt")
@Getter
@Slf4j
public class HmacKeyConfig {
    private String alg;
    private String issuer;
    private String audience;
    private Long accessTtlMinutes;
    private Long refreshTtlDays;
    private String activeKid;
    private Map<String, String> secrets = new HashMap<>();

    private final Map<String, SecretKey> verifyKeys = new HashMap<>();

    public void setAlg(String alg) {
        this.alg = alg;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public void setAccessTtlMinutes(Long accessTtlMinutes) {
        this.accessTtlMinutes = accessTtlMinutes;
    }

    public void setRefreshTtlDays(Long refreshTtlDays) {
        this.refreshTtlDays = refreshTtlDays;
    }

    public void setActiveKid(String activeKid) {
        this.activeKid = activeKid;
    }

    public void setSecrets(Map<String, String> secrets) {
        this.secrets = secrets != null ? secrets : new HashMap<>();
        this.verifyKeys.clear();
        this.secrets.forEach((kid, base64) -> {
            byte[] bytes = Decoders.BASE64.decode(base64);

            if (bytes.length < 32) {
                throw new IllegalArgumentException(
                        "Секрет HS256 для kid=" + kid + " должен быть длиной не менее 32 байт (256 бит)."
                );
            }

            verifyKeys.put(kid, Keys.hmacShaKeyFor(bytes));
        });

        log.info("JWT keys loaded: activeKid={}, totalKids={}", activeKid, verifyKeys.size());
    }

    public SecretKey getSigningKey() {
        SecretKey secretKey = verifyKeys.get(activeKid);

        if (secretKey == null) {
            throw new IllegalStateException("Активный kid не найден: " + activeKid);
        }

        return secretKey;
    }

    public SecretKey resolveByKid(String kid) {
        return verifyKeys.get(kid);
    }
}
