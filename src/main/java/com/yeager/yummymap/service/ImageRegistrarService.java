package com.yeager.yummymap.service;

import com.yeager.yummymap.image.StoredImage;

public interface ImageRegistrarService {
    Long register(StoredImage storedImage);
}
