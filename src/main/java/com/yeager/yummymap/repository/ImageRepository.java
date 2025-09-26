package com.yeager.yummymap.repository;

import com.yeager.yummymap.entity.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ImageRepository extends JpaRepository<Image, Long> {
    @Query("""
            SELECT i.imageId
            FROM Image i
            WHERE i.sha256 = :sha256
              and i.width = :width
              and i.height = :height
            """)
    Optional<Long> findIdByShaAndWidthAndHeight(@Param("sha256") String sha256, @Param("width") Integer width, @Param("height") Integer height);

    Optional<Image> findByStorageKey(String storageKey);
}
