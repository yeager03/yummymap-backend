package com.yeager.yummymap.service;

import java.math.BigDecimal;
import java.util.List;

public interface RecipeWriteService {
    Long upsertCategoryPath(List<String> slugs, List<String> titles);

    Long upsertRecipe(String slug, String title, String description, Integer totalMinutes, Long mainImageId);

    void linkRecipeToCategory(Long recipeId, Long categoryId);

    /* ingredients */

    void deleteRecipeIngredients(Long recipeId);

    Long upsertIngredient(String title);

    void insertRecipeIngredient(Long recipeId, Long ingredientId, BigDecimal amount, String unit, String note, Integer position);

    /* steps */

    void deleteRecipeSteps(Long recipeId);

    void insertRecipeStep(Long recipeId, Integer stepNumber, String text, Long imageId);
}
