package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Category;
import com.yeager.yummymap.repository.projection.CategoryChildRow;
import com.yeager.yummymap.repository.projection.CategoryPath;
import com.yeager.yummymap.repository.projection.CategoryTreeRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlug(String slug);

    @Query(value = """
            SELECT r.recipe_id AS recipeId, p.slug AS parentSlug, p.title AS parentTitle, c.slug AS leafSlug, c.title AS leafTitle
            FROM recipes r
                     JOIN categories c ON r.category_id = c.category_id
                     LEFT JOIN categories p ON c.parent_category_id = p.category_id
            WHERE r.recipe_id IN (:recipeIds)
            """, nativeQuery = true)
    List<CategoryPath> findCategoryPaths(@Param("recipeIds") List<Long> recipeIds);

    @Query(value = """
            SELECT p.category_id      AS parentId,
                   p.slug             AS parentSlug,
                   p.title            AS parentTitle,
                   c.category_id      AS childId,
                   c.slug             AS childSlug,
                   c.title            AS childTitle,
                   COUNT(r.recipe_id) AS recipesCount
            FROM categories p
                     LEFT JOIN categories c ON c.parent_category_id = p.category_id
                     LEFT JOIN recipes r ON r.category_id = c.category_id
            WHERE p.parent_category_id IS NULL
            GROUP BY p.category_id, p.slug, p.title, c.category_id, c.slug, c.title
            ORDER BY p.category_id ASC, c.category_id ASC
            """, nativeQuery = true)
    List<CategoryTreeRow> fetchCategoryTree();

    @Query(value = """
            SELECT c.category_id      AS categoryId,
                   c.slug             AS slug,
                   c.title            AS title,
                   COUNT(r.recipe_id) AS recipesCount,
                   p.category_id      AS parentId,
                   p.slug             AS parentSlug,
                   p.title            AS parentTitle
            FROM categories c
                     JOIN categories p ON p.category_id = c.parent_category_id
                     LEFT JOIN recipes r ON r.category_id = c.category_id
            WHERE c.parent_category_id = :parentId
            GROUP BY c.category_id, c.slug, c.title, p.category_id, p.slug, p.title
            ORDER BY c.category_id ASC
            """, nativeQuery = true)
    List<CategoryChildRow> fetchChildrenWithCounts(@Param("parentId") Long parentId);
}
