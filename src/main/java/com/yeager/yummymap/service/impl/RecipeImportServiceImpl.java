package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.recipe.ingredient.ImportIngredientRequest;
import com.yeager.yummymap.dto.recipe.ImportRecipeRequest;
import com.yeager.yummymap.dto.recipe.step.ImportStepRequest;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ImageStorageException;
import com.yeager.yummymap.image.ImageStorage;
import com.yeager.yummymap.image.StoredImage;
import com.yeager.yummymap.service.RecipeImportService;
import com.yeager.yummymap.service.RecipeWriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecipeImportServiceImpl implements RecipeImportService {
    private final ImageStorage imageStorage;
    private final ImageRegistrarServiceImpl imageRegistrarService;
    private final RecipeWriteService recipeWriteService;

    @Override
    @Transactional
    public Long importOne(ImportRecipeRequest dto) throws ImageStorageException {
        if (dto.getDishPath().size() != dto.getDishPathTitles().size()) {
            throw new BadRequestException("Количество элементов в dishPath и dishPathTitles должно совпадать.");
        }

        Long leafCategoryId = recipeWriteService.upsertCategoryPath(dto.getDishPath(), dto.getDishPathTitles());

        Long mainImageId = null;
        if (dto.getMainImageUrl() != null && !dto.getMainImageUrl().isEmpty()) {
            StoredImage storedImage = imageStorage.downloadAndStore(dto.getMainImageUrl());

            mainImageId = imageRegistrarService.register(storedImage);
        }

        Long recipeId = recipeWriteService.upsertRecipe(dto.getSlug(), dto.getTitle(), dto.getDescription(), dto.getTotalMinutes(), mainImageId);

        recipeWriteService.linkRecipeToCategory(recipeId, leafCategoryId);

        recipeWriteService.deleteRecipeIngredients(recipeId);

        for (int i = 0; i < dto.getIngredients().size(); i++) {
            ImportIngredientRequest ingredientRequest = dto.getIngredients().get(i);

            Long ingredientId = recipeWriteService.upsertIngredient(ingredientRequest.getTitle());

            recipeWriteService.insertRecipeIngredient(recipeId, ingredientId, ingredientRequest.getAmount(), ingredientRequest.getUnit(), ingredientRequest.getNote(), i);
        }

        recipeWriteService.deleteRecipeSteps(recipeId);

        for (ImportStepRequest stepRequest : dto.getSteps()) {
            Long stepImageId = null;

            if (stepRequest.getImageUrl() != null && !stepRequest.getImageUrl().isEmpty()) {
                StoredImage ssi = imageStorage.downloadAndStore(stepRequest.getImageUrl());
                stepImageId = imageRegistrarService.register(ssi);
            }

            recipeWriteService.insertRecipeStep(recipeId, stepRequest.getNumber(), stepRequest.getText(), stepImageId);
        }

        return recipeId;
    }
}
