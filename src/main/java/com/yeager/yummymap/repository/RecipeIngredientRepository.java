package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.RecipeIngredient;
import com.yeager.yummymap.entity.RecipeIngredientId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeIngredientRepository extends JpaRepository<RecipeIngredient, RecipeIngredientId> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            DELETE
            FROM RecipeIngredient ri
            WHERE ri.recipe.recipeId = :recipeId
            """)
    int deleteByRecipeId(@Param("recipeId") Long recipeId);

    @Query("""
            SELECT ri
            FROM RecipeIngredient ri
                     JOIN FETCH ri.ingredient i
            WHERE ri.recipe.recipeId = :recipeId
            ORDER BY ri.recipeIngredientId.position ASC
            """)
    List<RecipeIngredient> findAllForDetails(@Param("recipeId") Long recipeId);
}
