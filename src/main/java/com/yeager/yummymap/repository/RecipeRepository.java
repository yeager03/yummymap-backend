package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long>, JpaSpecificationExecutor<Recipe> {
    Optional<Recipe> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndRecipeIdNot(String slug, Long recipeId);

    @Query("""
            SELECT r
            FROM Recipe r
                     LEFT JOIN FETCH r.mainImage mi
                LEFT JOIN FETCH r.category c
                LEFT JOIN FETCH c.parentCategory p
            WHERE r.slug = :slug
            """)
    Optional<Recipe> findBySlugWithCategoryAndImage(@Param("slug") String slug);

    @Query("""
            SELECT r
            FROM Recipe r
                     LEFT JOIN FETCH r.mainImage mi
                LEFT JOIN FETCH r.category c
                LEFT JOIN FETCH c.parentCategory p
            WHERE r.recipeId = :id
            """)
    Optional<Recipe> findByIdWithCategoryAndImage(@Param("id") Long id);


    @Query("""
            SELECT COUNT(r)
            FROM Recipe r
            WHERE r.mainImage.imageId = :imageId
            """)
    long countRecipesUsingImage(@Param("imageId") Long imageId);
}
