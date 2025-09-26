package com.yeager.yummymap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "recipe_ingredients",
        indexes = {
                @Index(name = "idx_recipe_ingredients_recipe_id", columnList = "recipe_id"),
                @Index(name = "idx_recipe_ingredients_ingredient_id", columnList = "ingredient_id")
        }
)
@Getter
@Setter
@ToString(exclude = {"recipe", "ingredient"})
@EqualsAndHashCode(of = {"recipeIngredientId"})
public class RecipeIngredient {
    @EmbeddedId
    private RecipeIngredientId recipeIngredientId;

    @MapsId("recipeId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @MapsId("ingredientId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(name = "amount", precision = 10, scale = 3)
    private BigDecimal amount;

    @Column(name = "unit", length = 32)
    private String unit;

    @Column(name = "note")
    private String note;
}
