package com.yeager.yummymap.entity;

import com.yeager.yummymap.model.enums.RecipeStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "recipes",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_recipes_slug", columnNames = "slug")
        },
        indexes = {
                @Index(name = "idx_recipes_title", columnList = "title"),
                @Index(name = "idx_recipes_status", columnList = "status"),
                @Index(name = "idx_recipes_main_image_id", columnList = "main_image_id")
        })
@Getter
@Setter
@ToString(exclude = {"mainImage", "category", "recipeIngredients", "recipeSteps"})
@EqualsAndHashCode(of = {"recipeId"})
public class Recipe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recipe_id", nullable = false)
    private Long recipeId;

    @Column(name = "slug", nullable = false)
    private String slug;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "total_minutes", nullable = false)
    private Integer totalMinutes;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "main_image_id")
    private Image mainImage;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private RecipeStatus status = RecipeStatus.PUBLISHED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @OneToMany(mappedBy = "recipe", fetch = FetchType.LAZY)
    private List<RecipeIngredient> recipeIngredients = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", fetch = FetchType.LAZY)
    private List<RecipeStep> recipeSteps = new ArrayList<>();

    @Generated(event = {EventType.INSERT})
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)"
    )
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)"
    )
    private Instant updatedAt;

    @Column(name = "rating_count", nullable = false)
    private Integer ratingCount = 0;

    @Column(name = "rating_sum", nullable = false, precision = 12, scale = 1)
    private BigDecimal ratingSum = BigDecimal.ZERO;
}
