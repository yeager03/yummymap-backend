package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.entity.*;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.model.enums.RecipeStatus;
import com.yeager.yummymap.repository.*;
import com.yeager.yummymap.service.RecipeWriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RecipeWriteServiceImpl implements RecipeWriteService {
    private final CategoryRepository categoryRepository;
    private final RecipeRepository recipeRepository;
    private final ImageRepository imageRepository;
    private final RecipeStepRepository recipeStepRepository;
    private final IngredientRepository ingredientRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;

    @Override
    @Transactional
    public Long upsertCategoryPath(List<String> slugs, List<String> titles) {
        if (slugs == null || slugs.isEmpty()) {
            throw new BadRequestException("slugs is empty");
        }

        Category parent = null;
        Category current = null;

        for (int i = 0; i < slugs.size(); i++) {
            String slug = slugs.get(i);
            String title = (titles != null && titles.size() > i && titles.get(i) != null && !titles.get(i).isEmpty())
                    ? titles.get(i)
                    : slug;

            Optional<Category> optional = categoryRepository.findBySlug(slug);

            if (optional.isPresent()) {
                current = optional.get();

                if (!title.equals(current.getTitle())) {
                    current.setTitle(title);
                }

                if ((parent == null && current.getParentCategory() != null) ||
                        (parent != null && (current.getParentCategory() == null || !parent.getCategoryId().equals(current.getParentCategory().getCategoryId())))
                ) {
                    current.setParentCategory(parent);
                }
            } else {
                Category newCategory = new Category();

                newCategory.setSlug(slug);
                newCategory.setTitle(title);
                newCategory.setParentCategory(parent);

                current = newCategory;
            }

            current = categoryRepository.save(current);
            parent = current;
        }

        return current.getCategoryId();
    }

    @Override
    @Transactional
    public Long upsertRecipe(String slug, String title, String description, Integer totalMinutes, Long mainImageId) {
        if (slug == null || slug.isEmpty()) {
            throw new BadRequestException("slug is empty");
        }

        if (title == null || title.isEmpty()) {
            throw new BadRequestException("title is empty");
        }

        Recipe recipe;
        Optional<Recipe> optional = recipeRepository.findBySlug(slug);

        if (optional.isPresent()) {
            recipe = optional.get();
        } else {
            recipe = new Recipe();

            recipe.setSlug(slug);
        }

        recipe.setTitle(title);
        recipe.setDescription(description);
        recipe.setTotalMinutes(totalMinutes);
        recipe.setStatus(RecipeStatus.PUBLISHED);


        if (mainImageId != null) {
            Image image = imageRepository.findById(mainImageId)
                    .orElseThrow(() -> new NotFoundException("mainImageId not found: " + mainImageId));

            recipe.setMainImage(image);
        } else {
            recipe.setMainImage(null);
        }

        recipe = recipeRepository.save(recipe);
        return recipe.getRecipeId();
    }

    @Override
    @Transactional
    public void linkRecipeToCategory(Long recipeId, Long categoryId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("recipe not found: " + recipeId));

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("category not found: " + categoryId));

        if (category.getChildren() != null && !category.getChildren().isEmpty()) {
            throw new BadRequestException("category must be a leaf");
        }

        recipe.setCategory(category);
    }

    @Override
    @Transactional
    public void deleteRecipeIngredients(Long recipeId) {
        recipeIngredientRepository.deleteByRecipeId(recipeId);
    }

    @Override
    @Transactional
    public Long upsertIngredient(String title) {
        if (title == null || title.isEmpty()) {
            throw new BadRequestException("ingredient title is empty");
        }

        Optional<Ingredient> optional = ingredientRepository.findByTitle(title);

        if (optional.isPresent()) {
            return optional.get().getIngredientId();
        }

        Ingredient ingredient = new Ingredient();

        ingredient.setTitle(title);

        ingredient = ingredientRepository.save(ingredient);

        return ingredient.getIngredientId();
    }

    @Override
    @Transactional
    public void insertRecipeIngredient(Long recipeId, Long ingredientId, BigDecimal amount, String unit, String note, Integer position) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("recipe not found: " + recipeId));

        Ingredient ingredient = ingredientRepository.findById(ingredientId)
                .orElseThrow(() -> new NotFoundException("ingredient not found: " + ingredientId));

        RecipeIngredient recipeIngredient = new RecipeIngredient();
        RecipeIngredientId recipeIngredientId = new RecipeIngredientId();

        recipeIngredientId.setRecipeId(recipe.getRecipeId());
        recipeIngredientId.setIngredientId(ingredient.getIngredientId());
        recipeIngredientId.setPosition(position);

        recipeIngredient.setRecipeIngredientId(recipeIngredientId);
        recipeIngredient.setRecipe(recipe);
        recipeIngredient.setIngredient(ingredient);
        recipeIngredient.setAmount(amount);
        recipeIngredient.setUnit(unit);
        recipeIngredient.setNote(note);

        recipeIngredientRepository.save(recipeIngredient);
    }

    @Override
    @Transactional
    public void deleteRecipeSteps(Long recipeId) {
        recipeStepRepository.deleteByRecipeId(recipeId);
    }

    @Override
    @Transactional
    public void insertRecipeStep(Long recipeId, Integer stepNumber, String text, Long imageId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("recipe not found: " + recipeId));

        RecipeStep recipeStep = new RecipeStep();

        recipeStep.setRecipe(recipe);
        recipeStep.setStepNumber(stepNumber);
        recipeStep.setText(text);

        if (imageId != null) {
            Image image = imageRepository.findById(imageId)
                    .orElseThrow(() -> new NotFoundException("step image not found: " + imageId));

            recipeStep.setImage(image);
        } else {
            recipeStep.setImage(null);
        }

        recipeStepRepository.save(recipeStep);
    }
}
