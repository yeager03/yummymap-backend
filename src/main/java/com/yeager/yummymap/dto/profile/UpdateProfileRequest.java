package com.yeager.yummymap.dto.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
    @Size(min = 2, max = 100, message = "{profile.firstName.size}")
    @NotBlank(message = "{profile.firstName.notBlank}")
    private String firstName;

    @Size(min = 2, max = 100, message = "{profile.lastName.size}")
    @NotBlank(message = "{profile.lastName.notBlank}")
    private String lastName;
}
