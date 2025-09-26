package com.yeager.yummymap.dto.recipe;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecipeListQueryParams {
    @Min(value = 1, message = "{recipes.list.page.min}")
    private Integer page = 1;

    @Min(value = 1, message = "{recipes.list.limit.min}")
    @Max(value = 100, message = "{recipes.list.limit.max}")
    private Integer limit = 10;

    @Pattern(
            regexp = "title|totalMinutes|createdAt",
            message = "{recipes.list.sort.invalid}"
    )
    private String sort = "createdAt";

    @Pattern(
            regexp = "asc|desc",
            message = "{recipes.list.order.invalid}"
    )
    private String order = "asc";

    private List<@Min(value = 1, message = "{recipes.list.categoryIds.element.min}") Long> categoryIds;

    @Size(max = 100, message = "{recipes.list.search.size}")
    private String search;
}
