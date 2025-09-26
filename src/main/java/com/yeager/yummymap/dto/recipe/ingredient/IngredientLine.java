package com.yeager.yummymap.dto.recipe.ingredient;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IngredientLine {
    private String title;
    private BigDecimal amount;
    private String unit;
    private String note;
    private Integer position;
}
