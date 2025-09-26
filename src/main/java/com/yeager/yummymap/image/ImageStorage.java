package com.yeager.yummymap.image;

import com.yeager.yummymap.exception.ImageStorageException;
import org.springframework.web.multipart.MultipartFile;

public interface ImageStorage {
    StoredImage downloadAndStore(String url) throws ImageStorageException;

    StoredImage store(MultipartFile file) throws ImageStorageException;

    void deleteByStorageKey(String storageKey) throws ImageStorageException;
}
