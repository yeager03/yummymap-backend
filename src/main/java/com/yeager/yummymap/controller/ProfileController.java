package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.api.ApiMessageResponse;
import com.yeager.yummymap.dto.profile.ChangePasswordRequest;
import com.yeager.yummymap.dto.profile.ProfileResponse;
import com.yeager.yummymap.dto.profile.UpdateProfileRequest;
import com.yeager.yummymap.security.authentication.CustomUserDetails;
import com.yeager.yummymap.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal CustomUserDetails principal) {
        Long userId = principal.getUser().getUserId();

        ProfileResponse profile = profileService.getProfile(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(profile);
    }

    @PatchMapping
    public ResponseEntity<ProfileResponse> updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody UpdateProfileRequest dto
    ) {
        Long userId = principal.getUser().getUserId();

        ProfileResponse updatedProfile = profileService.updateProfile(userId, dto);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedProfile);
    }

    @PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProfileResponse> updateAvatar(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestPart("avatar") MultipartFile avatar
    ) {
        Long userId = principal.getUser().getUserId();

        ProfileResponse updatedProfile = profileService.updateAvatar(userId, avatar);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedProfile);
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<ApiMessageResponse> deleteAvatar(@AuthenticationPrincipal CustomUserDetails principal) {
        Long userId = principal.getUser().getUserId();

        profileService.deleteAvatar(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("Ваш аватар удалён."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiMessageResponse> changePassword(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody ChangePasswordRequest dto
    ) {
        Long userId = principal.getUser().getUserId();

        profileService.changePassword(userId, dto.getCurrentPassword(), dto.getNewPassword());

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new ApiMessageResponse("Пароль изменён."));
    }
}
