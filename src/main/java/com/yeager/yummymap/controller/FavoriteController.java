package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.favorite.FavoriteListQueryParams;
import com.yeager.yummymap.dto.recipe.RecipeCardResponse;
import com.yeager.yummymap.exception.UnauthorizedException;
import com.yeager.yummymap.security.authentication.CustomUserDetails;
import com.yeager.yummymap.service.FavoriteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService favoriteService;

    @GetMapping
    public ResponseEntity<PageResponse<RecipeCardResponse>> getFavorites(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute FavoriteListQueryParams params
    ) {
        Long userId = principal.getUser().getUserId();

        PageResponse<RecipeCardResponse> page = favoriteService.getFavorites(userId, params);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(page);
    }

    @GetMapping("/{recipeId}")
    public ResponseEntity<Map<String, Boolean>> isFavorite(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId
    ) {
        Long userId = principal.getUser().getUserId();

        boolean isFavorite = favoriteService.isFavorite(userId, recipeId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(Map.of("favorite", isFavorite));
    }

    @PostMapping("/{recipeId}")
    public ResponseEntity<Void> addToFavorites(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId
    ) {
        Long userId = principal.getUser().getUserId();

        favoriteService.addToFavorites(userId, recipeId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .build();
    }

    @DeleteMapping("/{recipeId}")
    public ResponseEntity<Void> removeFromFavorites(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable
            @Positive(message = "{common.id.positive}")
            Long recipeId
    ) {
        Long userId = principal.getUser().getUserId();

        favoriteService.removeFromFavorites(userId, recipeId);

        return ResponseEntity
                .noContent()
                .build();
    }
}
