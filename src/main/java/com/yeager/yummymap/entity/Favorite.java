package com.yeager.yummymap.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(
        name = "favorites",
        indexes = {
                @Index(name = "idx_favorites_user_id_created_at", columnList = "user_id, created_at DESC"),
                @Index(name = "idx_favorites_recipe_id", columnList = "recipe_id"),
        }
)
@Getter
@Setter
@ToString(exclude = {"user", "recipe"})
@EqualsAndHashCode(of = {"favoriteId"})
public class Favorite {
    @EmbeddedId
    private FavoriteId favoriteId;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @MapsId("recipeId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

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
