package com.yeager.yummymap.dto.recipe.ingredient;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportIngredientRequest {
    @Length(max = 100, message = "{ingredient.title.size}")
    @NotBlank(message = "{ingredient.title.notBlank}")
    private String title;

    @DecimalMin(value = "0.0", message = "{ingredient.amount.min}")
    private BigDecimal amount;

    @Size(max = 50, message = "{ingredient.unit.size}")
    private String unit;

    @Size(max = 255, message = "{ingredient.note.size}")
    private String note;
}
