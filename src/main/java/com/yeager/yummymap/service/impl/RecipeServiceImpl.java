package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.recipe.*;
import com.yeager.yummymap.dto.recipe.ingredient.ImportIngredientRequest;
import com.yeager.yummymap.dto.recipe.ingredient.IngredientLine;
import com.yeager.yummymap.dto.recipe.step.CreateStepRequest;
import com.yeager.yummymap.dto.recipe.step.ImportStepRequest;
import com.yeager.yummymap.dto.recipe.step.StepLine;
import com.yeager.yummymap.dto.recipe.step.UpdateStepRequest;
import com.yeager.yummymap.entity.*;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ConflictException;
import com.yeager.yummymap.exception.ImageStorageException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.image.ImageStorage;
import com.yeager.yummymap.image.ImageUrlResolver;
import com.yeager.yummymap.image.StoredImage;
import com.yeager.yummymap.model.enums.RecipeStatus;
import com.yeager.yummymap.repository.*;
import com.yeager.yummymap.repository.projection.CategoryPath;
import com.yeager.yummymap.service.ImageRegistrarService;
import com.yeager.yummymap.service.RecipeService;
import com.yeager.yummymap.repository.spec.RecipeSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecipeServiceImpl implements RecipeService {
    private final RecipeRepository recipeRepository;
    private final RecipeIngredientRepository recipeIngredientRepository;
    private final RecipeStepRepository recipeStepRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientRepository ingredientRepository;
    private final FavoriteRepository favoriteRepository;
    private final ImageRepository imageRepository;
    private final ImageUrlResolver imageUrlResolver;
    private final ImageStorage imageStorage;
    private final ImageRegistrarService imageRegistrarService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RecipeCardResponse> getRecipes(RecipeListQueryParams params, Long userId) {
        Pageable pageable = toPageable(params);

        Specification<Recipe> specifications = Specification.<Recipe>unrestricted()
                .and(RecipeSpecifications.statusPublished())
                .and(RecipeSpecifications.inCategoryIds(params.getCategoryIds()))
                .and(RecipeSpecifications.textSearch(params.getSearch()));

        Page<Recipe> page = recipeRepository.findAll(specifications, pageable);

        List<Long> recipeIds = page
                .getContent()
                .stream()
                .map(Recipe::getRecipeId)
                .toList();

        Map<Long, CategoryPath> pathByRecipeId = recipeIds.isEmpty()
                ? Map.of()
                : categoryRepository
                .findCategoryPaths(recipeIds)
                .stream()
                .collect(Collectors.toMap(CategoryPath::getRecipeId, path -> path));

        Set<Long> favoriteIds = (userId != null && !recipeIds.isEmpty())
                ? new HashSet<>(favoriteRepository.findFavoriteRecipeIds(userId, recipeIds))
                : Set.of();

        List<RecipeCardResponse> items = page
                .getContent()
                .stream()
                .map(recipe -> {
                    RecipeCardResponse cardResponse = toCard(recipe, pathByRecipeId.get(recipe.getRecipeId()));
                    cardResponse.setFavorite(favoriteIds.contains(recipe.getRecipeId()));
                    return cardResponse;
                })
                .toList();

        PageResponse.PageMeta pageMeta = toPageMeta(page, params);

        Map<String, Object> filters = toFilters(params);

        return new PageResponse<>(items, pageMeta, filters);
    }

    @Override
    @Transactional(readOnly = true)
    public RecipeDetailsResponse getRecipeBySlug(String slug, Long userId) {
        Recipe recipe = recipeRepository.findBySlugWithCategoryAndImage(slug)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + slug));

        RecipeDetailsResponse recipeDetails = toDetails(recipe);

        if (userId != null) {
            boolean isFavorite = favoriteRepository.existsByUserIdAndRecipeId(userId, recipe.getRecipeId());

            recipeDetails.setFavorite(isFavorite);
        } else {
            recipeDetails.setFavorite(false);
        }

        return recipeDetails;
    }

    @Override
    @Transactional
    public RecipeDetailsResponse createRecipe(CreateRecipeRequest dto, MultipartFile mainImage, List<MultipartFile> stepImages) {
        String slug = dto.getSlug().trim().toLowerCase(Locale.ROOT);

        if (recipeRepository.existsBySlug(slug)) {
            throw new ConflictException("Рецепт со slug '" + slug + "' уже существует.");
        }

        Category leaf = categoryRepository.findById(dto.getLeafCategoryId())
                .orElseThrow(() -> new NotFoundException("Категория не найдена: " + dto.getLeafCategoryId()));

        if (leaf.getChildren() != null && !leaf.getChildren().isEmpty()) {
            throw new BadRequestException("Категория должна быть листовой.");
        }

        Image main = null;

        try {
            if (mainImage != null && !mainImage.isEmpty()) {
                StoredImage stored = imageStorage.store(mainImage);

                Long imageId = imageRegistrarService.register(stored);

                main = imageRepository.findById(imageId).orElse(null);
            } else if (dto.getMainImageUrl() != null && !dto.getMainImageUrl().isBlank()) {
                StoredImage stored = imageStorage.downloadAndStore(dto.getMainImageUrl());

                Long imageId = imageRegistrarService.register(stored);

                main = imageRepository.findById(imageId).orElse(null);
            }
        } catch (ImageStorageException e) {
            throw new BadRequestException("Не удалось сохранить основное изображение: " + e.getMessage());
        }

        Recipe recipe = new Recipe();

        recipe.setSlug(slug);
        recipe.setTitle(dto.getTitle().trim());
        recipe.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        recipe.setTotalMinutes(dto.getTotalMinutes() != null ? dto.getTotalMinutes() : 0);
        recipe.setCategory(leaf);
        recipe.setMainImage(main);
        recipe.setStatus(RecipeStatus.PUBLISHED);

        recipe = recipeRepository.save(recipe);

        List<ImportIngredientRequest> ingredientRequests = dto.getIngredients() != null ? dto.getIngredients() : List.of();
        for (int i = 0; i < ingredientRequests.size(); i++) {
            ImportIngredientRequest ingredientRequest = ingredientRequests.get(i);

            String title = ingredientRequest.getTitle().trim();

            Ingredient ingredient = ingredientRepository.findByTitle(title)
                    .orElseGet(() -> {
                        Ingredient created = new Ingredient();

                        created.setTitle(title);

                        return ingredientRepository.save(created);
                    });

            RecipeIngredient recipeIngredient = new RecipeIngredient();
            RecipeIngredientId recipeIngredientId = new RecipeIngredientId();

            recipeIngredientId.setRecipeId(recipe.getRecipeId());
            recipeIngredientId.setIngredientId(ingredient.getIngredientId());
            recipeIngredientId.setPosition(i);

            recipeIngredient.setRecipeIngredientId(recipeIngredientId);
            recipeIngredient.setRecipe(recipe);
            recipeIngredient.setIngredient(ingredient);

            String unit = ingredientRequest.getUnit() != null
                    ? ingredientRequest.getUnit().trim().toLowerCase(Locale.ROOT)
                    : null;
            String note = ingredientRequest.getNote() != null
                    ? ingredientRequest.getNote().trim().toLowerCase(Locale.ROOT)
                    : null;

            recipeIngredient.setAmount(ingredientRequest.getAmount());
            recipeIngredient.setUnit(unit);
            recipeIngredient.setNote(note);

            recipeIngredientRepository.save(recipeIngredient);
        }

        List<ImportStepRequest> stepRequests = (dto.getSteps() != null ? dto.getSteps() : List.<ImportStepRequest>of())
                .stream().sorted(Comparator.comparing(ImportStepRequest::getNumber)).toList();

        int files = stepImages != null ? stepImages.size() : 0;

        for (int i = 0; i < stepRequests.size(); i++) {
            ImportStepRequest stepRequest = stepRequests.get(i);
            Image stepImage = null;

            MultipartFile file = (i < files) ? stepImages.get(i) : null;
            try {
                if (file != null && !file.isEmpty()) {
                    StoredImage stored = imageStorage.store(file);

                    Long imageId = imageRegistrarService.register(stored);

                    stepImage = imageRepository.findById(imageId).orElse(null);
                } else if (stepRequest.getImageUrl() != null && !stepRequest.getImageUrl().isBlank()) {
                    StoredImage stored = imageStorage.downloadAndStore(stepRequest.getImageUrl());

                    Long imageId = imageRegistrarService.register(stored);

                    stepImage = imageRepository.findById(imageId).orElse(null);
                }
            } catch (ImageStorageException e) {
                throw new BadRequestException("Не удалось сохранить изображение шага #" + stepRequest.getNumber() + ": " + e.getMessage());
            }

            RecipeStep step = new RecipeStep();

            step.setRecipe(recipe);
            step.setStepNumber(stepRequest.getNumber());
            step.setText(stepRequest.getText().trim());
            step.setImage(stepImage);

            recipeStepRepository.save(step);
        }

        return toDetails(recipe);
    }

    @Override
    @Transactional
    public RecipeDetailsResponse updateRecipe(Long recipeId, UpdateRecipeRequest dto) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        if (dto.getSlug() != null && !dto.getSlug().isBlank()) {
            String newSlug = dto.getSlug().trim().toLowerCase(Locale.ROOT);

            if (!newSlug.equals(recipe.getSlug()) && recipeRepository.existsBySlugAndRecipeIdNot(newSlug, recipeId)) {
                throw new ConflictException("Рецепт со slug '" + newSlug + "' уже существует.");
            }

            recipe.setSlug(newSlug);
        }

        if (dto.getTitle() != null) {
            recipe.setTitle(dto.getTitle().trim());
        }

        if (dto.getDescription() != null) {
            recipe.setDescription(dto.getDescription().trim());
        }

        if (dto.getTotalMinutes() != null) {
            recipe.setTotalMinutes(dto.getTotalMinutes());
        }

        if (dto.getLeafCategoryId() != null) {
            Category leaf = categoryRepository.findById(dto.getLeafCategoryId())
                    .orElseThrow(() -> new NotFoundException("Категория не найдена: " + dto.getLeafCategoryId()));

            if (leaf.getChildren() != null && !leaf.getChildren().isEmpty()) {
                throw new BadRequestException("Категория должна быть листовой.");
            }

            recipe.setCategory(leaf);
        }

        recipe = recipeRepository.saveAndFlush(recipe);

        return toDetails(recipe);
    }

    @Override
    @Transactional
    public RecipeDetailsResponse updateRecipeMainImage(Long recipeId, MultipartFile mainImage) {
        if (mainImage == null || mainImage.isEmpty()) {
            throw new BadRequestException("Файл изображения не передан или пустой.");
        }

        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        Image oldImage = recipe.getMainImage();

        try {
            StoredImage stored = imageStorage.store(mainImage);
            Long imageId = imageRegistrarService.register(stored);
            Image fresh = imageRepository.findById(imageId).orElse(null);

            recipe.setMainImage(fresh);

            recipeRepository.saveAndFlush(recipe);

            cleanupIfOrphan(oldImage);
        } catch (ImageStorageException e) {
            throw new BadRequestException("Не удалось сохранить основное изображение: " + e.getMessage());
        }

        return toDetails(recipe);
    }

    @Override
    @Transactional
    public void deleteRecipeMainImage(Long recipeId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        Image oldImage = recipe.getMainImage();

        recipe.setMainImage(null);

        recipeRepository.saveAndFlush(recipe);

        cleanupIfOrphan(oldImage);
    }

    @Override
    @Transactional
    public void deleteRecipe(Long recipeId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        Image mainImage = recipe.getMainImage();

        List<Image> stepImages = recipeStepRepository.findAllForDetails(recipeId)
                .stream()
                .map(RecipeStep::getImage)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        recipeStepRepository.deleteByRecipeId(recipeId);
        recipeIngredientRepository.deleteByRecipeId(recipeId);
        recipeRepository.delete(recipe);

        cleanupIfOrphan(mainImage);

        for (Image image : stepImages) {
            cleanupIfOrphan(image);
        }
    }

    @Override
    @Transactional
    public RecipeDetailsResponse updateIngredients(Long recipeId, List<ImportIngredientRequest> ingredients) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        recipeIngredientRepository.deleteByRecipeId(recipeId);

        if (ingredients != null && !ingredients.isEmpty()) {
            for (int i = 0; i < ingredients.size(); i++) {
                ImportIngredientRequest ingredientRequest = ingredients.get(i);

                String title = ingredientRequest.getTitle().trim();
                String unit = ingredientRequest.getUnit() != null ? ingredientRequest.getUnit().trim().toLowerCase(Locale.ROOT) : null;
                String note = ingredientRequest.getNote() != null ? ingredientRequest.getNote().trim().toLowerCase(Locale.ROOT) : null;

                Ingredient ingredient = ingredientRepository.findByTitle(title)
                        .orElseGet(() -> {
                            Ingredient created = new Ingredient();

                            created.setTitle(title);

                            return ingredientRepository.save(created);
                        });

                RecipeIngredient recipeIngredient = new RecipeIngredient();
                RecipeIngredientId recipeIngredientId = new RecipeIngredientId();

                recipeIngredientId.setRecipeId(recipe.getRecipeId());
                recipeIngredientId.setIngredientId(ingredient.getIngredientId());
                recipeIngredientId.setPosition(i);

                recipeIngredient.setRecipeIngredientId(recipeIngredientId);
                recipeIngredient.setRecipe(recipe);
                recipeIngredient.setIngredient(ingredient);

                recipeIngredient.setAmount(ingredientRequest.getAmount());
                recipeIngredient.setUnit(unit);
                recipeIngredient.setNote(note);

                recipeIngredientRepository.save(recipeIngredient);
            }
        }

        Recipe fresh = recipeRepository.findByIdWithCategoryAndImage(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        return toDetails(fresh);
    }

    @Override
    @Transactional
    public StepLine createStep(Long recipeId, CreateStepRequest dto) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        Integer number = dto.getNumber();

        if (recipeStepRepository.stepNumberExists(recipeId, number)) {
            throw new ConflictException("Шаг с номером " + number + " уже существует.");
        }

        String text = dto.getText().trim();

        if (text.isEmpty()) {
            throw new BadRequestException("Текст шага не может быть пустым.");
        }

        RecipeStep recipeStep = new RecipeStep();

        recipeStep.setRecipe(recipe);
        recipeStep.setStepNumber(number);
        recipeStep.setText(text);
        recipeStep.setImage(null);

        recipeStepRepository.saveAndFlush(recipeStep);

        return toStepLine(recipeStep);
    }

    @Override
    @Transactional
    public StepLine updateStep(Long recipeId, Integer number, UpdateStepRequest dto) {
        RecipeStep step = recipeStepRepository.findByRecipeIdAndStepNumberWithImage(recipeId, number)
                .orElseThrow(() -> new NotFoundException("Шаг не найден: #" + number));

        if (dto.getNumber() != null && !dto.getNumber().equals(step.getStepNumber())) {
            Integer newNum = dto.getNumber();

            if (recipeStepRepository.stepNumberExists(recipeId, newNum)) {
                throw new ConflictException("Шаг с номером " + newNum + " уже существует.");
            }

            step.setStepNumber(newNum);
        }

        if (dto.getText() != null) {
            String text = dto.getText().trim();

            if (text.isEmpty()) {
                throw new BadRequestException("Текст шага не может быть пустым.");
            }

            step.setText(text);
        }

        recipeStepRepository.saveAndFlush(step);

        return toStepLine(step);
    }

    @Override
    @Transactional
    public void deleteStep(Long recipeId, Integer number) {
        RecipeStep step = recipeStepRepository.findByRecipeIdAndStepNumberWithImage(recipeId, number)
                .orElseThrow(() -> new NotFoundException("Шаг не найден: #" + number));

        Image oldImage = step.getImage();

        recipeStepRepository.delete(step);

        cleanupIfOrphan(oldImage);
    }

    @Override
    @Transactional
    public StepLine replaceStepImage(Long recipeId, Integer number, MultipartFile stepImage) {
        if (stepImage == null || stepImage.isEmpty()) {
            throw new BadRequestException("Файл изображения не передан или пустой.");
        }

        RecipeStep step = recipeStepRepository.findByRecipeIdAndStepNumberWithImage(recipeId, number)
                .orElseThrow(() -> new NotFoundException("Шаг не найден: #" + number));

        Image oldImage = step.getImage();

        try {
            StoredImage stored = imageStorage.store(stepImage);
            Long imageId = imageRegistrarService.register(stored);
            Image fresh = imageRepository.findById(imageId).orElse(null);

            step.setImage(fresh);

            recipeStepRepository.saveAndFlush(step);

            cleanupIfOrphan(oldImage);
        } catch (ImageStorageException e) {
            throw new BadRequestException("Не удалось сохранить изображение шага: " + e.getMessage());
        }

        return toStepLine(step);
    }

    @Override
    @Transactional
    public StepLine replaceStepImageByUrl(Long recipeId, Integer number, String imageUrl) {
        RecipeStep step = recipeStepRepository.findByRecipeIdAndStepNumberWithImage(recipeId, number)
                .orElseThrow(() -> new NotFoundException("Шаг не найден: #" + number));

        Image oldImage = step.getImage();

        try {
            StoredImage stored = imageStorage.downloadAndStore(imageUrl);
            Long imageId = imageRegistrarService.register(stored);
            Image fresh = imageRepository.findById(imageId).orElse(null);

            step.setImage(fresh);
            recipeStepRepository.saveAndFlush(step);

            cleanupIfOrphan(oldImage);
        } catch (ImageStorageException e) {
            throw new BadRequestException("Не удалось сохранить изображение шага: " + e.getMessage());
        }

        return toStepLine(step);
    }

    @Override
    @Transactional
    public void deleteStepImage(Long recipeId, Integer number) {
        RecipeStep step = recipeStepRepository.findByRecipeIdAndStepNumberWithImage(recipeId, number)
                .orElseThrow(() -> new NotFoundException("Шаг не найден: #" + number));

        Image oldImage = step.getImage();

        if (oldImage == null) {
            return;
        }

        step.setImage(null);

        recipeStepRepository.saveAndFlush(step);

        cleanupIfOrphan(oldImage);
    }

    private void cleanupIfOrphan(Image image) {
        if (image == null) {
            return;
        }

        long usedInRecipes = recipeRepository.countRecipesUsingImage(image.getImageId());
        long usedInSteps = recipeStepRepository.countStepsUsingImage(image.getImageId());

        if (usedInRecipes == 0 && usedInSteps == 0) {
            boolean deletedFromFs = false;

            try {
                imageStorage.deleteByStorageKey(image.getStorageKey());
                deletedFromFs = true;
            } catch (ImageStorageException e) {
                // log.warn("Не удалось удалить файл {}: {}", image.getStorageKey(), e.toString());
            }

            if (deletedFromFs) {
                imageRepository.delete(image);
            }
        }
    }

    private Pageable toPageable(RecipeListQueryParams params) {
        Sort sort = "asc".equals(params.getOrder()) ? Sort.by(params.getSort()).ascending() : Sort.by(params.getSort()).descending();

        int page = params.getPage() - 1;
        int limit = params.getLimit();

        return PageRequest.of(page, limit, sort);
    }

    private PageResponse.PageMeta toPageMeta(Page<?> pageInfo, RecipeListQueryParams params) {
        int page = params.getPage();
        int limit = params.getLimit();
        long totalPages = pageInfo.getTotalPages();
        long totalElements = pageInfo.getTotalElements();

        return new PageResponse.PageMeta(page, limit, totalPages, totalElements);
    }

    private Map<String, Object> toFilters(RecipeListQueryParams params) {
        Map<String, Object> filters = new HashMap<>();

        if (params.getCategoryIds() != null && !params.getCategoryIds().isEmpty()) {
            filters.put("categoryIds", params.getCategoryIds());
        }

        if (params.getSearch() != null && !params.getSearch().isBlank()) {
            filters.put("search", params.getSearch());
        }

        filters.put("sort", params.getSort());
        filters.put("order", params.getOrder());

        return filters;
    }

    private BigDecimal averageRating(Recipe recipe) {
        int count = Optional.ofNullable(recipe.getRatingCount()).orElse(0);
        BigDecimal sum = Optional.ofNullable(recipe.getRatingSum()).orElse(BigDecimal.ZERO);

        if (count == 0) {
            return null;
        }

        return sum.divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
    }

    private RecipeCardResponse toCard(Recipe recipe, CategoryPath path) {
        String mainImageUrl = (recipe.getMainImage() != null) ? imageUrlResolver.toUrl(recipe.getMainImage().getStorageKey()) : null;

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

        card.setRatingCount(recipe.getRatingCount());
        card.setRatingAverage(averageRating(recipe));

        return card;
    }

    private RecipeDetailsResponse toDetails(Recipe recipe) {
        String mainImageUrl = (recipe.getMainImage() != null) ? imageUrlResolver.toUrl(recipe.getMainImage().getStorageKey()) : null;

        List<String> pathSlugs = new ArrayList<>();
        List<String> pathTitles = new ArrayList<>();

        if (recipe.getCategory() != null) {
            Category leaf = recipe.getCategory();

            if (leaf.getParentCategory() != null) {
                Category parent = leaf.getParentCategory();

                pathSlugs.add(parent.getSlug());
                pathTitles.add(parent.getTitle());
            }

            pathSlugs.add(leaf.getSlug());
            pathTitles.add(leaf.getTitle());
        }

        List<IngredientLine> ingredients = recipeIngredientRepository.findAllForDetails(recipe.getRecipeId())
                .stream()
                .map(ri -> new IngredientLine(
                        ri.getIngredient().getTitle(),
                        ri.getAmount(),
                        ri.getUnit(),
                        ri.getNote(),
                        ri.getRecipeIngredientId().getPosition()
                ))
                .toList();

        List<StepLine> steps = recipeStepRepository.findAllForDetails(recipe.getRecipeId())
                .stream()
                .map(rs -> new StepLine(
                        rs.getStepNumber(),
                        rs.getText(),
                        rs.getImage() != null ? imageUrlResolver.toUrl(rs.getImage().getStorageKey()) : null
                ))
                .toList();

        RecipeDetailsResponse recipeDetails = new RecipeDetailsResponse();

        recipeDetails.setRecipeId(recipe.getRecipeId());
        recipeDetails.setSlug(recipe.getSlug());
        recipeDetails.setTitle(recipe.getTitle());
        recipeDetails.setDescription(recipe.getDescription());
        recipeDetails.setTotalMinutes(recipe.getTotalMinutes());
        recipeDetails.setMainImageUrl(mainImageUrl);
        recipeDetails.setCategoryPathSlugs(pathSlugs);
        recipeDetails.setCategoryPathTitles(pathTitles);
        recipeDetails.setIngredients(ingredients);
        recipeDetails.setSteps(steps);

        recipeDetails.setRatingCount(recipe.getRatingCount());
        recipeDetails.setRatingAverage(averageRating(recipe));

        return recipeDetails;
    }

    private StepLine toStepLine(RecipeStep recipeStep) {
        StepLine stepLine = new StepLine();

        stepLine.setNumber(recipeStep.getStepNumber());
        stepLine.setText(recipeStep.getText());
        stepLine.setImageUrl(recipeStep.getImage() != null ? imageUrlResolver.toUrl(recipeStep.getImage().getStorageKey()) : null);

        return stepLine;
    }
}
