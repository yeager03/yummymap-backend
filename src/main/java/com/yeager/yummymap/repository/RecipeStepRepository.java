package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.RecipeStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecipeStepRepository extends JpaRepository<RecipeStep, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            DELETE
            FROM RecipeStep rs
            WHERE rs.recipe.recipeId = :recipeId
            """)
    int deleteByRecipeId(@Param("recipeId") Long recipeId);

    @Query("""
            SELECT rs
            FROM RecipeStep rs
                     LEFT JOIN FETCH rs.image img
            WHERE rs.recipe.recipeId = :recipeId
            ORDER BY rs.stepNumber ASC
            """)
    List<RecipeStep> findAllForDetails(@Param("recipeId") Long recipeId);

    @Query("""
            SELECT COUNT(rs)
            FROM RecipeStep rs
            WHERE rs.image.imageId = :imageId
            """)
    long countStepsUsingImage(@Param("imageId") Long imageId);

    @Query("""
            SELECT CASE WHEN COUNT(rs) > 0 THEN TRUE ELSE FALSE END
            FROM RecipeStep rs
            WHERE rs.recipe.recipeId = :recipeId
              AND rs.stepNumber = :number
            """)
    boolean stepNumberExists(@Param("recipeId") Long recipeId, @Param("number") Integer number);

    @Query("""
            SELECT rs
            FROM RecipeStep rs
                     LEFT JOIN FETCH rs.image img
            WHERE rs.recipe.recipeId = :recipeId AND rs.stepNumber = :number
            """)
    Optional<RecipeStep> findByRecipeIdAndStepNumberWithImage(@Param("recipeId") Long recipeId, @Param("number") Integer number);
}
