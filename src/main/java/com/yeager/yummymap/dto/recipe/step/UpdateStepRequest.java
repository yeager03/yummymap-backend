package com.yeager.yummymap.dto.recipe.step;

import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStepRequest {
    @Positive(message = "{step.number.positive}")
    private Integer number;

    @Length(max = 2000, message = "{step.text.size}")
    private String text;
}
