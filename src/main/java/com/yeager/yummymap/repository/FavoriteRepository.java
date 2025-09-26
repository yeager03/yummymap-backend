package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Favorite;
import com.yeager.yummymap.entity.FavoriteId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, FavoriteId> {
    @Query("""
            SELECT CASE WHEN COUNT(f) > 0 THEN TRUE ELSE FALSE END
            FROM Favorite f
            WHERE f.favoriteId.userId = :userId
              AND f.favoriteId.recipeId = :recipeId
            """)
    boolean existsByUserIdAndRecipeId(@Param("userId") Long userId, @Param("recipeId") Long recipeId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            DELETE
            FROM Favorite f
            WHERE f.favoriteId.userId = :userId
              AND f.favoriteId.recipeId = :recipeId
            """)
    int deleteByUserIdAndRecipeId(@Param("userId") Long userId, @Param("recipeId") Long recipeId);

    @Query("""
            SELECT f.favoriteId.recipeId
            FROM Favorite f
            WHERE f.favoriteId.userId = :userId
            ORDER BY f.createdAt DESC
            """)
    Page<Long> findRecipeIdsByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("""
            SELECT f.favoriteId.recipeId
            FROM Favorite f
            WHERE f.user.userId = :userId
              AND f.favoriteId.recipeId in :recipeIds
            """)
    List<Long> findFavoriteRecipeIds(Long userId, List<Long> recipeIds);
}
