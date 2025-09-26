package com.yeager.yummymap.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Optional;

public final class CookieUtil {
    private CookieUtil() {
    }

    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    public static void setRefreshCookie(HttpServletRequest request,
                                        HttpServletResponse response,
                                        String token,
                                        Integer maxAgeSeconds,
                                        String path,
                                        String sameSite) {
        boolean secure = request == null || request.isSecure();
        String cookiePath = (path != null && !path.isBlank()) ? path : "/";
        String samesite = (sameSite != null && !sameSite.isBlank()) ? sameSite : "Lax";

        StringBuilder stringBuilder = new StringBuilder();

        stringBuilder
                .append(REFRESH_TOKEN_COOKIE).append("=").append(token != null ? token : "");

        if (maxAgeSeconds != null) {
            stringBuilder.append("; Max-Age=").append(maxAgeSeconds);
        }

        stringBuilder
                .append("; Path=").append(cookiePath)
                .append("; HttpOnly");

        if (secure) {
            stringBuilder.append("; Secure");
        }

        stringBuilder.append("; SameSite=").append(samesite);

        response.addHeader("Set-Cookie", stringBuilder.toString());
    }

    public static void clearRefreshCookie(HttpServletRequest request,
                                          HttpServletResponse response,
                                          String path,
                                          String sameSite) {
        boolean secure = request == null || request.isSecure();
        String cookiePath = (path != null && !path.isBlank()) ? path : "/";
        String samesite = (sameSite != null && !sameSite.isBlank()) ? sameSite : "Lax";

        String header = String
                .format("%s=; Max-Age=0; Path=%s; HttpOnly%s; SameSite=%s",
                        REFRESH_TOKEN_COOKIE,
                        cookiePath,
                        secure ? "; Secure" : "",
                        samesite
                );

        response.addHeader("Set-Cookie", header);
    }

    public static Optional<Cookie> findCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null || name == null) {
            return Optional.empty();
        }

        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return Optional.of(cookie);
            }
        }

        return Optional.empty();
    }

    public static Optional<String> readRefreshCookie(HttpServletRequest request) {
        return findCookie(request, REFRESH_TOKEN_COOKIE).map(Cookie::getValue);
    }
}
