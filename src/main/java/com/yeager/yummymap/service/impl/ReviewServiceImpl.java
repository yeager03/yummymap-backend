package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.review.CreateReviewRequest;
import com.yeager.yummymap.dto.review.ReviewLine;
import com.yeager.yummymap.dto.review.ReviewListQueryParams;
import com.yeager.yummymap.dto.review.UpdateReviewRequest;
import com.yeager.yummymap.entity.Recipe;
import com.yeager.yummymap.entity.Review;
import com.yeager.yummymap.entity.User;
import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ConflictException;
import com.yeager.yummymap.exception.ForbiddenException;
import com.yeager.yummymap.exception.NotFoundException;
import com.yeager.yummymap.image.ImageUrlResolver;
import com.yeager.yummymap.model.enums.ReviewStatus;
import com.yeager.yummymap.repository.RecipeRepository;
import com.yeager.yummymap.repository.ReviewRepository;
import com.yeager.yummymap.repository.UserRepository;
import com.yeager.yummymap.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {
    private final ReviewRepository reviewRepository;
    private final RecipeRepository recipeRepository;
    private final UserRepository userRepository;
    private final ImageUrlResolver imageUrlResolver;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewLine> getReviews(Long recipeId, ReviewListQueryParams params, Long currentUserId) {
        if (!recipeRepository.existsById(recipeId)) {
            throw new NotFoundException("Рецепт не найден: " + recipeId);
        }

        Pageable pageable = toPageable(params);
        Page<Review> page = reviewRepository.findAllByRecipeId(recipeId, ReviewStatus.PUBLISHED, pageable);

        List<ReviewLine> items = page
                .getContent()
                .stream()
                .map(review -> toLine(review, currentUserId))
                .toList();

        PageResponse.PageMeta pageMeta = toPageMeta(page, params);
        Map<String, Object> filters = Map.of("scope", "reviews");

        return new PageResponse<>(items, pageMeta, filters);
    }

    @Override
    @Transactional
    public ReviewLine createReview(Long recipeId, Long userId, CreateReviewRequest dto) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new NotFoundException("Рецепт не найден: " + recipeId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        if (reviewRepository.existsByRecipeIdAndUserId(recipeId, userId)) {
            throw new ConflictException("Вы уже оставили отзыв к этому рецепту.");
        }

        Review review = new Review();

        review.setRecipe(recipe);
        review.setUser(user);

        BigDecimal rating = dto.getRating().setScale(1, RoundingMode.HALF_UP);

        review.setRating(rating);
        review.setComment(dto.getComment().trim());
        review.setStatus(ReviewStatus.PUBLISHED);

        review = reviewRepository.saveAndFlush(review);

        recipe.setRatingCount(recipe.getRatingCount() + 1);
        recipe.setRatingSum(recipe.getRatingSum().add(rating));

        recipeRepository.saveAndFlush(recipe);

        return toLine(review, userId);
    }

    @Override
    @Transactional
    public ReviewLine updateReview(Long recipeId, Long reviewId, Long userId, UpdateReviewRequest dto) {
        Review review = reviewRepository.findByIdAndRecipeIdWithUser(reviewId, recipeId)
                .orElseThrow(() -> new NotFoundException("Отзыв не найден: " + reviewId));

        if (!review.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException("Нельзя редактировать чужой отзыв.");
        }

        BigDecimal oldRating = review.getRating();
        boolean ratingChanged = false;

        if (dto.getRating() != null) {
            BigDecimal newRating = dto.getRating().setScale(1, RoundingMode.HALF_UP);

            if (newRating.compareTo(BigDecimal.ONE) < 0 || newRating.compareTo(new BigDecimal("5.0")) > 0) {
                throw new BadRequestException("Рейтинг должен быть от 1.0 до 5.0.");
            }

            if (newRating.compareTo(oldRating) != 0) {
                review.setRating(newRating);

                ratingChanged = true;
            }
        }

        if (dto.getComment() != null) {
            String comment = dto.getComment().trim();

            if (comment.isEmpty()) {
                throw new BadRequestException("Пожалуйста, напишите комментарий.");
            }

            review.setComment(comment);
        }

        reviewRepository.saveAndFlush(review);

        if (ratingChanged && review.getStatus() == ReviewStatus.PUBLISHED) {
            Recipe recipe = review.getRecipe();
            BigDecimal diff = review.getRating().subtract(oldRating);

            recipe.setRatingSum(recipe.getRatingSum().add(diff));

            recipeRepository.saveAndFlush(recipe);
        }

        return toLine(review, userId);
    }

    @Override
    @Transactional
    public void deleteReview(Long recipeId, Long reviewId, Long userId) {
        Review review = reviewRepository.findByIdAndRecipeIdWithUser(reviewId, recipeId)
                .orElseThrow(() -> new NotFoundException("Отзыв не найден: " + reviewId));

        if (!review.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException("Нельзя удалять чужой отзыв.");
        }

        boolean published = (review.getStatus() == ReviewStatus.PUBLISHED);
        BigDecimal rating = review.getRating();
        Recipe recipe = review.getRecipe();

        reviewRepository.delete(review);

        if (published) {
            int newCount = Math.max(0, recipe.getRatingCount() - 1);
            BigDecimal newSum = recipe.getRatingSum().subtract(rating);

            if (newSum.signum() < 0) {
                newSum = BigDecimal.ZERO;
            }

            recipe.setRatingCount(newCount);
            recipe.setRatingSum(newSum);

            recipeRepository.saveAndFlush(recipe);
        }
    }

    private Pageable toPageable(ReviewListQueryParams params) {
        Sort sort = Sort.by("createdAt").descending();

        int page = params.getPage() - 1;
        int limit = params.getLimit();

        return PageRequest.of(page, limit, sort);
    }

    private PageResponse.PageMeta toPageMeta(Page<?> pageInfo, ReviewListQueryParams params) {
        int page = params.getPage();
        int limit = params.getLimit();
        long totalPages = pageInfo.getTotalPages();
        long totalElements = pageInfo.getTotalElements();

        return new PageResponse.PageMeta(page, limit, totalPages, totalElements);
    }

    private ReviewLine toLine(Review review, Long currentUserId) {
        User user = review.getUser();

        String avatarUrl = null;
        if (user.getAvatarKey() != null) {
            avatarUrl = imageUrlResolver.toUrl(user.getAvatarKey());
        } else if (user.getAvatarUrl() != null) {
            avatarUrl = user.getAvatarUrl();
        }

        ReviewLine line = new ReviewLine();

        line.setReviewId(review.getReviewId());
        line.setUserId(user.getUserId());
        line.setFirstName(user.getFirstName());
        line.setLastName(user.getLastName());
        line.setAvatarUrl(avatarUrl);
        line.setRating(review.getRating());
        line.setComment(review.getComment());
        line.setCreatedAt(review.getCreatedAt());
        line.setMine(currentUserId != null && currentUserId.equals(user.getUserId()));

        return line;
    }
}
