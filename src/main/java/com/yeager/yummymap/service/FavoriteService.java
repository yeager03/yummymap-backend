package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.favorite.FavoriteListQueryParams;
import com.yeager.yummymap.dto.recipe.RecipeCardResponse;

public interface FavoriteService {
    PageResponse<RecipeCardResponse> getFavorites(Long userId, FavoriteListQueryParams params);

    boolean isFavorite(Long userId, Long recipeId);

    void addToFavorites(Long userId, Long recipeId);

    void removeFromFavorites(Long userId, Long recipeId);
}
