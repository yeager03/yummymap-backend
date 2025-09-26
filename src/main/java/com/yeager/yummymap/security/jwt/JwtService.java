package com.yeager.yummymap.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.SignatureException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.yeager.yummymap.entity.User;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
public class JwtService {
    private final HmacKeyConfig hmacKeyConfig;

    public JwtIssue generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(hmacKeyConfig.getAccessTtlMinutes(), ChronoUnit.MINUTES);
        Long expiresInSeconds = Duration.between(now, expiresAt).getSeconds();

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "access");
        claims.put("version", user.getAuthenticationVersion());
        claims.put("role", List.of("ROLE_" + user.getRole().name()));

        String token = Jwts.builder()
                .setHeaderParam("kid", hmacKeyConfig.getActiveKid())
                .setIssuer(hmacKeyConfig.getIssuer())
                .setAudience(hmacKeyConfig.getAudience())
                .setSubject(String.valueOf(user.getUserId()))
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(Date.from(now))
                .setNotBefore(Date.from(now.minusSeconds(60)))
                .setExpiration(Date.from(expiresAt))
                .addClaims(claims)
                .signWith(hmacKeyConfig.getSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        return new JwtIssue(token, expiresAt, expiresInSeconds);
    }

    public JwtIssue generateRefreshToken(User user, UUID jti) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(hmacKeyConfig.getRefreshTtlDays(), ChronoUnit.DAYS);
        Long expiresInSeconds = Duration.between(now, expiresAt).getSeconds();

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        claims.put("version", user.getAuthenticationVersion());

        String token = Jwts.builder()
                .setHeaderParam("kid", hmacKeyConfig.getActiveKid())
                .setIssuer(hmacKeyConfig.getIssuer())
                .setAudience(hmacKeyConfig.getAudience())
                .setSubject(String.valueOf(user.getUserId()))
                .setId(jti.toString())
                .setIssuedAt(Date.from(now))
                .setNotBefore(Date.from(now))
                .setExpiration(Date.from(expiresAt))
                .addClaims(claims)
                .signWith(hmacKeyConfig.getSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        return new JwtIssue(token, expiresAt, expiresInSeconds);
    }

    public Jws<Claims> parseAndValidate(String jwt) {
        return Jwts.parserBuilder()
                .requireIssuer(hmacKeyConfig.getIssuer())
                .requireAudience(hmacKeyConfig.getAudience())
                .setAllowedClockSkewSeconds(120)
                .setSigningKeyResolver(new SigningKeyResolverAdapter() {
                    @Override
                    public SecretKey resolveSigningKey(JwsHeader header, Claims claims) {
                        String kid = header.getKeyId();
                        SecretKey secretKey = hmacKeyConfig.resolveByKid(kid);

                        if (secretKey == null) {
                            throw new SignatureException("Неизвестный kid в заголовке токена: " + kid);
                        }

                        return secretKey;
                    }
                })
                .build()
                .parseClaimsJws(jwt);
    }

    public Boolean isAccess(Jws<Claims> jws) {
        return "access".equals(jws.getBody().get("type", String.class));
    }

    public Boolean isRefresh(Jws<Claims> jws) {
        return "refresh".equals(jws.getBody().get("type", String.class));
    }

    public Long getUserId(Jws<Claims> jws) {
        return Long.parseLong(jws.getBody().getSubject());
    }

    public Short getVersion(Jws<Claims> jws) {
        Short value = jws.getBody().get("version", Short.class);

        return value != null ? value : 0;
    }

    public String getJti(Jws<Claims> jws) {
        return jws.getBody().getId();
    }
}


