package com.yeager.yummymap.dto.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequest {
    @NotBlank(message = "{authentication.change-password.current.notBlank}")
    private String currentPassword;

    @Size(min = 8, max = 72, message = "{authentication.change-password.new.size}")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*_]).+$",
            message = "{authentication.change-password.new.weak}"
    )
    @NotBlank(message = "{authentication.change-password.new.notBlank}")
    private String newPassword;
}
