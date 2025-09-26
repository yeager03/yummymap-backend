package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.entity.Image;
import com.yeager.yummymap.image.StoredImage;
import com.yeager.yummymap.repository.ImageRepository;
import com.yeager.yummymap.service.ImageRegistrarService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ImageRegistrarServiceImpl implements ImageRegistrarService {
    private final ImageRepository imageRepository;

    @Override
    public Long register(StoredImage storedImage) {
        Optional<Long> existing = imageRepository.findIdByShaAndWidthAndHeight(storedImage.getSha256(), storedImage.getWidth(), storedImage.getHeight());

        if (existing.isPresent()) {
            return existing.get();
        }

        try {
            Image image = new Image();
            image.setStorageKey(storedImage.getStorageKey());
            image.setMimeType(storedImage.getMimeType());
            image.setWidth(storedImage.getWidth());
            image.setHeight(storedImage.getHeight());
            image.setBytes(storedImage.getBytes());
            image.setSha256(storedImage.getSha256());

            Image saved = imageRepository.save(image);

            return saved.getImageId();
        } catch (DataIntegrityViolationException e) {
            return imageRepository.findIdByShaAndWidthAndHeight(storedImage.getSha256(), storedImage.getWidth(), storedImage.getHeight())
                    .orElseThrow(() -> e);
        }
    }
}
