package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.profile.ProfileResponse;
import com.yeager.yummymap.dto.profile.UpdateProfileRequest;
import com.yeager.yummymap.entity.User;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ImageStorageException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.image.ImageStorage;
import com.yeager.yummymap.image.ImageUrlResolver;
import com.yeager.yummymap.image.StoredImage;
import com.yeager.yummymap.repository.UserRepository;
import com.yeager.yummymap.service.ProfileService;
import com.yeager.yummymap.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {
    private final UserRepository userRepository;
    private final ImageUrlResolver imageUrlResolver;
    private final ImageStorage imageStorage;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        return toProfileResponse(user);
    }

    @Override
    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        user.setFirstName(capitalize(dto.getFirstName().trim()));
        user.setLastName(capitalize(dto.getLastName().trim()));

        userRepository.saveAndFlush(user);

        return toProfileResponse(user);
    }

    @Override
    @Transactional
    public ProfileResponse updateAvatar(Long userId, MultipartFile avatar) {
        if (avatar == null || avatar.isEmpty()) {
            throw new BadRequestException("Файл изображения не передан или пустой.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        String oldKey = user.getAvatarKey();

        try {
            StoredImage stored = imageStorage.store(avatar);

            user.setAvatarKey(stored.getStorageKey());
            user.setAvatarUrl(null);
            user.setAvatarUpdatedAt(Instant.now());

            userRepository.saveAndFlush(user);

            deleteOldAvatar(oldKey);

            return toProfileResponse(user);
        } catch (ImageStorageException e) {
            throw new BadRequestException("Не удалось сохранить аватар: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void deleteAvatar(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        String oldKey = user.getAvatarKey();

        user.setAvatarKey(null);
        user.setAvatarUrl(null);
        user.setAvatarUpdatedAt(null);

        userRepository.saveAndFlush(user);

        deleteOldAvatar(oldKey);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Текущий пароль неверен.");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("Новый пароль совпадает с текущим.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());

        short current = Optional.ofNullable(user.getAuthenticationVersion()).orElse((short) 0);
        user.setAuthenticationVersion((short) (current + 1));

        userRepository.saveAndFlush(user);

        sessionService.revokeAllActiveByUserId(userId);
    }

    private void deleteOldAvatar(String oldKey) {
        if (oldKey == null || oldKey.isBlank()) {
            return;
        }

        try {
            imageStorage.deleteByStorageKey(oldKey);
        } catch (ImageStorageException e) {
            // log.warn("Не удалось удалить файл {}: {}", image.getStorageKey(), e.toString());
        }
    }

    private String capitalize(String input) {
        return input.substring(0, 1).toUpperCase(Locale.ROOT) + input.substring(1).toLowerCase(Locale.ROOT);
    }

    private ProfileResponse toProfileResponse(User user) {
        ProfileResponse profileResponse = new ProfileResponse();

        profileResponse.setUserId(user.getUserId());
        profileResponse.setFirstName(user.getFirstName());
        profileResponse.setLastName(user.getLastName());
        profileResponse.setEmail(user.getEmail());

        String avatarUrl = null;
        if (user.getAvatarKey() != null) {
            avatarUrl = imageUrlResolver.toUrl(user.getAvatarKey());
        } else if (user.getAvatarUrl() != null) {
            avatarUrl = user.getAvatarUrl();
        }

        profileResponse.setAvatarUrl(avatarUrl);

        return profileResponse;
    }
}
