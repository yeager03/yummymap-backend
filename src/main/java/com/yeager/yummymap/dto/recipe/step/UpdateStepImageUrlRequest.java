package com.yeager.yummymap.dto.recipe.step;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStepImageUrlRequest {
    @Length(max = 2048, message = "{step.imageUrl.size}")
    @URL(message = "{step.imageUrl.url}")
    @NotBlank(message = "{step.imageUrl.notBlank}")
    private String imageUrl;
}
