package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.favorite.FavoriteListQueryParams;
import com.yeager.yummymap.dto.recipe.RecipeCardResponse;
import com.yeager.yummymap.entity.Favorite;
import com.yeager.yummymap.entity.FavoriteId;
import com.yeager.yummymap.entity.Recipe;
import com.yeager.yummymap.entity.User;
import com.yeager.yummymap.exception.ConflictException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.image.ImageUrlResolver;
import com.yeager.yummymap.repository.CategoryRepository;
import com.yeager.yummymap.repository.FavoriteRepository;
import com.yeager.yummymap.repository.RecipeRepository;
import com.yeager.yummymap.repository.UserRepository;
import com.yeager.yummymap.repository.projection.CategoryPath;
import com.yeager.yummymap.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final RecipeRepository recipeRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ImageUrlResolver imageUrlResolver;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RecipeCardResponse> getFavorites(Long userId, FavoriteListQueryParams params) {
        Pageable pageable = toPageable(params);

        Page<Long> page = favoriteRepository.findRecipeIdsByUserId(userId, pageable);
        List<Long> recipeIds = page.getContent();

        if (recipeIds.isEmpty()) {
            List<RecipeCardResponse> items = List.of();
            PageResponse.PageMeta pageMeta = toPageMeta(page, params);
            Map<String, Object> filters = Map.of("scope", "favorites");

            return new PageResponse<>(items, pageMeta, filters);
        }

        List<Recipe> recipes = recipeRepository.findAllById(recipeIds);

        Map<Long, Recipe> recipeByRecipeId = recipes
                .stream()
                .collect(Collectors.toMap(Recipe::getRecipeId, recipe -> recipe));

        Map<Long, CategoryPath> pathByRecipeId = categoryRepository
                .findCategoryPaths(recipeIds)
                .stream()
                .collect(Collectors.toMap(CategoryPath::getRecipeId, path -> path));

        List<RecipeCardResponse> items = recipeIds
                .stream()
                .map(recipeByRecipeId::get)
                .filter(Objects::nonNull)
                .map(recipe -> toCard(recipe, pathByRecipeId.get(recipe.getRecipeId())))
                .toList();

        PageResponse.PageMeta pageMeta = toPageMeta(page, params);
        Map<String, Object> filters = Map.of("scope", "favorites");

        return new PageResponse<>(items, pageMeta, filters);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavorite(Long userId, Long recipeId) {
        return favoriteRepository.existsByUserIdAndRecipeId(userId, recipeId);
    }

    @Override
    @Transactional
    public void addToFavorites(Long userId, Long recipeId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        if (favoriteRepository.existsByUserIdAndRecipeId(userId, recipeId)) {
            throw new ConflictException("Рецепт уже в избранном.");
        }

        User user = userRepository.getReferenceById(userId);

        Favorite favorite = new Favorite();
        FavoriteId favoriteId = new FavoriteId();

        favoriteId.setUserId(userId);
        favoriteId.setRecipeId(recipeId);

        favorite.setFavoriteId(favoriteId);
        favorite.setUser(user);
        favorite.setRecipe(recipe);

        favoriteRepository.save(favorite);
    }

    @Override
    @Transactional
    public void removeFromFavorites(Long userId, Long recipeId) {
        recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        int affected = favoriteRepository.deleteByUserIdAndRecipeId(userId, recipeId);

        if (affected == 0) {
            throw new NotFoundException("В избранном такого рецепта нет.");
        }
    }

    private Pageable toPageable(FavoriteListQueryParams params) {
        Sort sort = Sort.by("createdAt").descending();

        int page = params.getPage() - 1;
        int limit = params.getLimit();

        return PageRequest.of(page, limit, sort);
    }

    private PageResponse.PageMeta toPageMeta(Page<?> pageInfo, FavoriteListQueryParams params) {
        int page = params.getPage();
        int limit = params.getLimit();
        long totalPages = pageInfo.getTotalPages();
        long totalElements = pageInfo.getTotalElements();

        return new PageResponse.PageMeta(page, limit, totalPages, totalElements);
    }

    private RecipeCardResponse toCard(Recipe recipe, CategoryPath path) {
        String mainImageUrl = (recipe.getMainImage() != null)
                ? imageUrlResolver.toUrl(recipe.getMainImage().getStorageKey())
                : null;

        List<String> slugs = List.of();
        List<String> titles = List.of();

        if (path != null) {
            if (path.getParentSlug() != null) {
                slugs = List.of(path.getParentSlug(), path.getLeafSlug());
                titles = List.of(path.getParentTitle(), path.getLeafTitle());
            } else {
                slugs = List.of(path.getLeafSlug());
                titles = List.of(path.getLeafTitle());
            }
        }

        RecipeCardResponse card = new RecipeCardResponse();

        card.setRecipeId(recipe.getRecipeId());
        card.setSlug(recipe.getSlug());
        card.setTitle(recipe.getTitle());
        card.setDescription(recipe.getDescription());
        card.setMainImageUrl(mainImageUrl);
        card.setTotalMinutes(recipe.getTotalMinutes());
        card.setCategoryPathSlugs(slugs);
        card.setCategoryPathTitles(titles);
        card.setFavorite(true);

        return card;
    }
}
