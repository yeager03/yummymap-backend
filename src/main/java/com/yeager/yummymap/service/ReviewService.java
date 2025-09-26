package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.api.PageResponse;
import com.yeager.yummymap.dto.review.CreateReviewRequest;
import com.yeager.yummymap.dto.review.ReviewLine;
import com.yeager.yummymap.dto.review.ReviewListQueryParams;
import com.yeager.yummymap.dto.review.UpdateReviewRequest;

public interface ReviewService {
    PageResponse<ReviewLine> getReviews(Long recipeId, ReviewListQueryParams params, Long userId);

    ReviewLine createReview(Long recipeId, Long userId, CreateReviewRequest dto);

    ReviewLine updateReview(Long recipeId, Long reviewId, Long userId, UpdateReviewRequest dto);

    void deleteReview(Long recipeId, Long reviewId, Long userId);
}
