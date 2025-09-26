package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.recipe.*;
import com.yeager.yummymap.dto.recipe.ingredient.ImportIngredientRequest;
import com.yeager.yummymap.dto.recipe.step.CreateStepRequest;
import com.yeager.yummymap.dto.recipe.step.StepLine;
import com.yeager.yummymap.dto.recipe.step.UpdateStepRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RecipeService {
    PageResponse<RecipeCardResponse> getRecipes(RecipeListQueryParams params, Long userId);

    RecipeDetailsResponse getRecipeBySlug(String slug, Long userId);

    RecipeDetailsResponse createRecipe(CreateRecipeRequest dto, MultipartFile mainImage, List<MultipartFile> stepImages);

    RecipeDetailsResponse updateRecipe(Long recipeId, UpdateRecipeRequest dto);

    RecipeDetailsResponse updateRecipeMainImage(Long recipeId, MultipartFile mainImage);

    void deleteRecipeMainImage(Long recipeId);

    void deleteRecipe(Long recipeId);

    RecipeDetailsResponse updateIngredients(Long recipeId, List<ImportIngredientRequest> ingredients);

    StepLine createStep(Long recipeId, CreateStepRequest dto);

    StepLine updateStep(Long recipeId, Integer number, UpdateStepRequest dto);

    void deleteStep(Long recipeId, Integer number);

    StepLine replaceStepImage(Long recipeId, Integer number, MultipartFile stepImage);

    StepLine replaceStepImageByUrl(Long recipeId, Integer number, String imageUrl);

    void deleteStepImage(Long recipeId, Integer number);
}
