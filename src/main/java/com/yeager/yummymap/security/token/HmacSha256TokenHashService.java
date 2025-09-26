package com.yeager.yummymap.security.token;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class HmacSha256TokenHashService implements TokenHashService {
    @Value("${security.tokens.pepper:}")
    private String pepperBase64;

    private SecretKeySpec keySpec;

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    @PostConstruct
    public void init() {
        if (pepperBase64 == null || pepperBase64.isBlank()) {
            throw new IllegalStateException("Отсутствует секрет pepper для токенов (property: security.tokens.pepper).");
        }

        byte[] key;
        try {
            key = B64D.decode(pepperBase64);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Некорректный формат pepper: ожидается Base64URL без паддинга.", ex);
        }

        if (key.length < 32) {
            throw new IllegalStateException("Секрет pepper слишком короткий: требуется не менее 32 байт (256 бит).");
        }

        this.keySpec = new SecretKeySpec(key, "HmacSHA256");
    }

    @Override
    public String hash(String token) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(keySpec);
            byte[] digest = mac.doFinal(token.getBytes(StandardCharsets.UTF_8));
            return B64.encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось вычислить HMAC-SHA-256 для токена.", e);
        }
    }

    @Override
    public boolean matches(String token, String storedHash) {
        try {
            byte[] expected = B64D.decode(storedHash);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(keySpec);
            byte[] actual = mac.doFinal(token.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(actual, expected);
        } catch (IllegalArgumentException e) {
            return false;
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось проверить соответствие токена.", e);
        }
    }
}
