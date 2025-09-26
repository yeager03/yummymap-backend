package com.yeager.yummymap.dto.recipe.step;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportStepRequest {
    @Positive(message = "{step.number.positive}")
    @NotNull(message = "{step.number.notNull}")
    private Integer number;

    @Length(max = 2000, message = "{step.text.size}")
    @NotBlank(message = "{step.text.notBlank}")
    private String text;

    @Length(max = 2048, message = "{step.imageUrl.size}")
    @URL(message = "{step.imageUrl.url}")
    private String imageUrl;
}
