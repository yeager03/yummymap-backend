package com.yeager.yummymap.dto.recipe;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecipeCardResponse {
    private Long recipeId;
    private String slug;
    private String title;
    private String description;
    private Integer totalMinutes;
    private String mainImageUrl;
    List<String> categoryPathSlugs;
    List<String> categoryPathTitles;
    private boolean favorite;
    private Integer ratingCount;
    private BigDecimal ratingAverage;
}
