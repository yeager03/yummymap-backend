package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Review;
import com.yeager.yummymap.model.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    @Query("""
            SELECT r
            FROM Review r
                     JOIN FETCH r.user u
            WHERE r.recipe.recipeId = :recipeId
              AND r.status = :status
            ORDER BY r.createdAt DESC
            """)
    Page<Review> findAllByRecipeId(@Param("recipeId") Long recipeId, @Param("status") ReviewStatus status, Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(r) > 0 THEN TRUE ELSE FALSE END
            FROM Review r
            WHERE r.recipe.recipeId = :recipeId
              AND r.user.userId = :userId
            """)
    boolean existsByRecipeIdAndUserId(@Param("recipeId") Long recipeId, @Param("userId") Long userId);

    @Query("""
            SELECT r
            FROM Review r
                     JOIN FETCH r.user u
            WHERE r.reviewId = :reviewId
              AND r.recipe.recipeId = :recipeId
            """)
    Optional<Review> findByIdAndRecipeIdWithUser(@Param("reviewId") Long reviewId, @Param("recipeId") Long recipeId);
}
