package com.yeager.yummymap.dto.recipe;

import com.yeager.yummymap.dto.recipe.ingredient.ImportIngredientRequest;
import com.yeager.yummymap.dto.recipe.step.ImportStepRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportRecipeRequest {
    @Length(max = 255, message = "{recipe.create.slug.size}")
    @Pattern(regexp = "[a-z0-9_\\-]+", message = "{recipe.create.slug.pattern}")
    @NotBlank(message = "{recipe.create.slug.notBlank}")
    private String slug;

    @Length(max = 255, message = "{recipe.create.title.size}")
    @NotBlank(message = "{recipe.create.title.notBlank}")
    private String title;

    @Length(max = 5000, message = "{recipe.create.description.size}")
    private String description;

    @Min(value = 0, message = "{recipe.create.totalMinutes.min}")
    @NotNull(message = "{recipe.create.totalMinutes.notNull}")
    private Integer totalMinutes;

    @NotEmpty(message = "{recipe.import.dishPath.notEmpty}")
    private List<
            @Length(max = 255, message = "{recipe.import.dishPath.element.size}")
            @Pattern(regexp = "[a-z0-9_\\-]+", message = "{recipe.import.dishPath.element.pattern}")
            @NotBlank(message = "{recipe.import.dishPath.element.notBlank}")
                    String
            > dishPath;

    @NotEmpty(message = "{recipe.import.dishPathTitles.notEmpty}")
    private List<
            @Length(max = 255, message = "{recipe.import.dishPathTitles.element.size}")
            @NotBlank(message = "{recipe.import.dishPathTitles.element.notBlank}")
                    String
            > dishPathTitles;

    @Length(max = 2048, message = "{recipe.create.mainImageUrl.size}")
    @URL(message = "{recipe.create.mainImageUrl.url}")
    private String mainImageUrl;

    @NotEmpty(message = "{recipe.create.ingredients.notEmpty}")
    @Valid
    private List<ImportIngredientRequest> ingredients;

    @NotEmpty(message = "{recipe.create.steps.notEmpty}")
    @Valid
    private List<ImportStepRequest> steps;
}
