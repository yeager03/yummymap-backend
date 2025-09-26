package com.yeager.yummymap.image;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalImageUrlResolver implements ImageUrlResolver {
    private final String publicBaseUrl;
    private final String backendUrl;

    public LocalImageUrlResolver(
            @Value("${storage.images.public-base-url}") String publicBaseUrl,
            @Value("${app.backend-url}") String backendUrl
    ) {
        this.publicBaseUrl = trimTrailingSlash(publicBaseUrl);
        this.backendUrl = trimTrailingSlash(backendUrl);
    }

    @Override
    public String toUrl(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return null;
        }

        String path = ensureLeadingSlash(publicBaseUrl) + "/" + storageKey;

        if (isAbsolute(publicBaseUrl)) {
            return publicBaseUrl + "/" + storageKey;
        }

        if (!backendUrl.isBlank()) {
            return backendUrl + path;
        }

        return path;
    }

    private static boolean isAbsolute(String url) {
        String normalizedUrl = url.toLowerCase();
        return normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://");
    }

    private static String trimTrailingSlash(String string) {
        return (string != null && string.endsWith("/")) ? string.substring(0, string.length() - 1) : (string == null ? "" : string);
    }

    private static String ensureLeadingSlash(String string) {
        if (string == null || string.isBlank()) {
            return "";
        }

        return string.startsWith("/") ? string : "/" + string;
    }
}
