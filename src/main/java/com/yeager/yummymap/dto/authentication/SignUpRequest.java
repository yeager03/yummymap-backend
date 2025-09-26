package com.yeager.yummymap.dto.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SignUpRequest {
    @Size(min = 2, max = 100, message = "{authentication.sign-up.firstName.size}")
    @NotBlank(message = "{authentication.sign-up.firstName.notBlank}")
    private String firstName;

    @Size(min = 2, max = 100, message = "{authentication.sign-up.lastName.size}")
    @NotBlank(message = "{authentication.sign-up.lastName.notBlank}")
    private String lastName;

    @Size(max = 255, message = "{authentication.sign-up.email.size}")
    @Email(message = "{authentication.sign-up.email.invalid}")
    @NotBlank(message = "{authentication.sign-up.email.notBlank}")
    private String email;

    @Size(min = 8, max = 72, message = "{authentication.sign-up.password.size}")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*_]).+$",
            message = "{authentication.sign-up.password.weak}"
    )
    @NotBlank(message = "{authentication.sign-up.password.notBlank}")
    private String password;
}
