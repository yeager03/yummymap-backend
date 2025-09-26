package com.yeager.yummymap.image;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashSet;
import java.util.Set;

@ConfigurationProperties(prefix = "storage.images")
@Getter
@Setter
public class StorageProperties {
    private String basePath;
    private String publicBaseUrl;
    private Long maxSizeBytes = (long) (15 * 1024 * 1024);
    private String allowedMime = "image/jpg, image/jpeg, image/png, image/webp";
    private Integer connectTimeoutMs = 5000;
    private Integer readTimeoutMs = 15000;

    public Set<String> allowedMimeSet() {
        String[] array = allowedMime.split(", ");
        Set<String> set = new HashSet<>();

        for (String mime : array) {
            set.add(mime.trim().toLowerCase());
        }

        return set;
    }
}


