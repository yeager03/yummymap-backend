package com.yeager.yummymap.dto.recipe;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRecipeRequest {
    @Length(max = 255, message = "{recipe.create.slug.size}")
    @Pattern(regexp = "[a-z0-9_\\-]+", message = "{recipe.create.slug.pattern}")
    private String slug;

    @Length(max = 255, message = "{recipe.create.title.size}")
    private String title;

    @Length(max = 5000, message = "{recipe.create.description.size}")
    private String description;

    @Min(value = 0, message = "{recipe.create.totalMinutes.min}")
    private Integer totalMinutes;

    @Positive(message = "{recipe.create.leafCategoryId.positive}")
    private Long leafCategoryId;
}
