package com.yeager.yummymap.dto.recipe.step;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateStepRequest {
    @Positive(message = "{step.number.positive}")
    @NotNull(message = "{step.number.notNull}")
    private Integer number;

    @Length(max = 2000, message = "{step.text.size}")
    @NotBlank(message = "{step.text.notBlank}")
    private String text;
}
