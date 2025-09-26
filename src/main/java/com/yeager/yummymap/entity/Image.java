package com.yeager.yummymap.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(
        name = "images",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_images_storage_key", columnNames = "storage_key"),
                @UniqueConstraint(name = "uq_images_sha256_width_height", columnNames = {"sha256", "width", "height"})
        },
        indexes = {
                @Index(name = "idx_images_sha256", columnList = "sha256"),
                @Index(name = "idx_images_width_height", columnList = "width, height")
        })
@Getter
@Setter
@ToString
@EqualsAndHashCode(of = {"imageId"})
public class Image {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id", nullable = false)
    private Long imageId;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "mime_type", nullable = false, length = 64)
    private String mimeType;

    @Column(name = "width", nullable = false)
    private Integer width;

    @Column(name = "height", nullable = false)
    private Integer height;

    @Column(name = "bytes", nullable = false)
    private Long bytes;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Generated(event = {EventType.INSERT})
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)"
    )
    private Instant createdAt;
}
