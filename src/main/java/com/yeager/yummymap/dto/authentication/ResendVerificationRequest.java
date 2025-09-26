package com.yeager.yummymap.dto.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResendVerificationRequest {
    @Size(max = 255, message = "{authentication.sign-in.email.size}")
    @Email(message = "{authentication.sign-in.email.invalid}")
    @NotBlank(message = "{authentication.sign-in.email.notBlank}")
    private String email;
}
