package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.recipe.*;
import com.yeager.yummymap.dto.recipe.ingredient.ImportIngredientRequest;
import com.yeager.yummymap.dto.recipe.step.CreateStepRequest;
import com.yeager.yummymap.dto.recipe.step.StepLine;
import com.yeager.yummymap.dto.recipe.step.UpdateStepImageUrlRequest;
import com.yeager.yummymap.dto.recipe.step.UpdateStepRequest;
import com.yeager.yummymap.dto.review.CreateReviewRequest;
import com.yeager.yummymap.dto.review.ReviewLine;
import com.yeager.yummymap.dto.review.ReviewListQueryParams;
import com.yeager.yummymap.dto.review.UpdateReviewRequest;
import com.yeager.yummymap.security.authentication.CustomUserDetails;
import com.yeager.yummymap.service.RecipeService;
import com.yeager.yummymap.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.Length;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/recipes")
@RequiredArgsConstructor
public class RecipeController {
    private final RecipeService recipeService;
    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<PageResponse<RecipeCardResponse>> getRecipes(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute RecipeListQueryParams params
    ) {
        Long userId = (principal != null) ? principal.getUser().getUserId() : null;

        PageResponse<RecipeCardResponse> page = recipeService.getRecipes(params, userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(page);
    }

    @GetMapping("/{slug}")
    public ResponseEntity<RecipeDetailsResponse> getRecipeBySlug(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable
            @Length(max = 255, message = "{recipe.slug.size}")
            @Pattern(regexp = "[a-z0-9_\\-]+", message = "{recipe.slug.pattern}")
            String slug
    ) {
        Long userId = (principal != null) ? principal.getUser().getUserId() : null;

        RecipeDetailsResponse recipeDetails = recipeService.getRecipeBySlug(slug, userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(recipeDetails);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecipeDetailsResponse> createRecipe(
            @Valid @RequestPart("data") CreateRecipeRequest dto,
            @RequestPart(value = "mainImage", required = false) MultipartFile mainImage,
            @RequestPart(value = "stepImages", required = false) List<MultipartFile> stepImages
    ) {
        RecipeDetailsResponse createdRecipe = recipeService.createRecipe(dto, mainImage, stepImages);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdRecipe);
    }

    @PatchMapping("/{recipeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecipeDetailsResponse> updateRecipe(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @Valid @RequestBody UpdateRecipeRequest dto
    ) {
        RecipeDetailsResponse updatedRecipe = recipeService.updateRecipe(recipeId, dto);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedRecipe);
    }

    @PutMapping(value = "/{recipeId}/main-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecipeDetailsResponse> updateRecipeMainImage(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @RequestPart("mainImage") MultipartFile mainImage
    ) {
        RecipeDetailsResponse updatedRecipe = recipeService.updateRecipeMainImage(recipeId, mainImage);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedRecipe);
    }

    @DeleteMapping("/{recipeId}/main-image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRecipeMainImage(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId
    ) {
        recipeService.deleteRecipeMainImage(recipeId);

        return ResponseEntity
                .noContent()
                .build();
    }

    @DeleteMapping("/{recipeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRecipe(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId
    ) {
        recipeService.deleteRecipe(recipeId);

        return ResponseEntity
                .noContent()
                .build();
    }

    @PutMapping("/{recipeId}/ingredients")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecipeDetailsResponse> updateIngredients(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @Valid @RequestBody
            List<@NotNull(message = "{recipe.update.ingredients.element.notNull}") @Valid ImportIngredientRequest> ingredients
    ) {
        RecipeDetailsResponse updatedRecipe = recipeService.updateIngredients(recipeId, ingredients);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedRecipe);
    }

    @PostMapping("/{recipeId}/steps")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StepLine> createStep(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @Valid @RequestBody CreateStepRequest dto
    ) {
        StepLine createdStep = recipeService.createStep(recipeId, dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdStep);
    }

    @PatchMapping("/{recipeId}/steps/{number}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StepLine> updateStep(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{step.number.positive}")
            Integer number,
            @Valid @RequestBody UpdateStepRequest dto
    ) {
        StepLine updatedStep = recipeService.updateStep(recipeId, number, dto);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedStep);
    }

    @DeleteMapping("/{recipeId}/steps/{number}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteStep(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{step.number.positive}")
            Integer number
    ) {
        recipeService.deleteStep(recipeId, number);

        return ResponseEntity
                .noContent()
                .build();
    }

    @PutMapping(value = "/{recipeId}/steps/{number}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StepLine> replaceStepImageMultipart(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{step.number.positive}")
            Integer number,
            @RequestPart("stepImage") MultipartFile stepImage
    ) {
        StepLine updatedStep = recipeService.replaceStepImage(recipeId, number, stepImage);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedStep);
    }

    @PutMapping(value = "/{recipeId}/steps/{number}/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StepLine> replaceStepImageByUrl(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{step.number.positive}")
            Integer number,
            @Valid @RequestBody UpdateStepImageUrlRequest dto
    ) {
        StepLine updatedStep = recipeService.replaceStepImageByUrl(recipeId, number, dto.getImageUrl());

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedStep);
    }

    @DeleteMapping("/{recipeId}/steps/{number}/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteStepImage(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{step.number.positive}")
            Integer number
    ) {
        recipeService.deleteStepImage(recipeId, number);

        return ResponseEntity
                .noContent()
                .build();
    }

    @GetMapping("/{recipeId}/reviews")
    public ResponseEntity<PageResponse<ReviewLine>> getReviews(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @Valid @ModelAttribute ReviewListQueryParams params,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Long userId = (principal != null) ? principal.getUser().getUserId() : null;

        PageResponse<ReviewLine> reviews = reviewService.getReviews(recipeId, params, userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(reviews);
    }

    @PostMapping("/{recipeId}/reviews")
    public ResponseEntity<ReviewLine> createReview(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateReviewRequest dto
    ) {
        Long userId = principal.getUser().getUserId();

        ReviewLine createReview = reviewService.createReview(recipeId, userId, dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createReview);
    }

    @PatchMapping("/{recipeId}/reviews/{reviewId}")
    public ResponseEntity<ReviewLine> updateReview(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long reviewId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody UpdateReviewRequest dto
    ) {
        Long userId = principal.getUser().getUserId();

        ReviewLine updatedReview = reviewService.updateReview(recipeId, reviewId, userId, dto);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(updatedReview);
    }


    @DeleteMapping("/{recipeId}/reviews/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId,
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long reviewId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Long userId = principal.getUser().getUserId();

        reviewService.deleteReview(recipeId, reviewId, userId);

        return ResponseEntity
                .noContent()
                .build();
    }
}
