package com.yeager.yummymap.image;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public class StoredImage {
    private final String storageKey;
    private final String mimeType;
    private final Integer width;
    private final Integer height;
    private final Long bytes;
    private final String sha256;
}
