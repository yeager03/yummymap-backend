package com.yeager.yummymap.security.token;

public interface TokenHashService {
    String hash(String token);

    boolean matches(String token, String storedHash);
}
