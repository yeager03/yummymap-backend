package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.profile.ProfileResponse;
import com.yeager.yummymap.dto.profile.UpdateProfileRequest;
import org.springframework.web.multipart.MultipartFile;

public interface ProfileService {
    ProfileResponse getProfile(Long userId);

    ProfileResponse updateProfile(Long userId, UpdateProfileRequest dto);

    ProfileResponse updateAvatar(Long userId, MultipartFile avatar);

    void deleteAvatar(Long userId);

    void changePassword(Long userId, String currentPassword, String newPassword);
}
