package com.yeager.yummymap.dto.recipe;

import com.yeager.yummymap.dto.recipe.ingredient.IngredientLine;
import com.yeager.yummymap.dto.recipe.step.StepLine;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecipeDetailsResponse {
    private Long recipeId;
    private String slug;
    private String title;
    private String description;
    private Integer totalMinutes;
    private String mainImageUrl;
    private List<String> categoryPathSlugs;
    private List<String> categoryPathTitles;
    private List<IngredientLine> ingredients;
    private List<StepLine> steps;
    private boolean favorite;
    private Integer ratingCount;
    private BigDecimal ratingAverage;
}
