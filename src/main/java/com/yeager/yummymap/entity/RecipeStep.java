package com.yeager.yummymap.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(
        name = "recipe_steps",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_recipe_steps_recipe_id_step_number", columnNames = {"recipe_id", "step_number"})
        },
        indexes = {
                @Index(name = "idx_recipe_steps_recipe_id", columnList = "recipe_id"),
                @Index(name = "idx_recipe_steps_image_id", columnList = "image_id")
        })
@Getter
@Setter
@ToString(exclude = {"recipe", "image"})
@EqualsAndHashCode(of = {"stepId"})
public class RecipeStep {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "step_id", nullable = false)
    private Long stepId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(name = "step_number", nullable = false)
    private Integer stepNumber;

    @Column(name = "text", columnDefinition = "TEXT")
    private String text;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_id")
    private Image image;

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
