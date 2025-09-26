package com.yeager.yummymap.repository.spec;

import com.yeager.yummymap.entity.*;
import com.yeager.yummymap.model.enums.RecipeStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Locale;

public final class RecipeSpecifications {
    public static Specification<Recipe> statusPublished() {
        return (root, query, builder) -> builder.equal(root.get("status"), RecipeStatus.PUBLISHED);
    }

    public static Specification<Recipe> inCategoryIds(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return null;
        }

        return (root, query, builder) ->
                root.get("category").get("categoryId").in(categoryIds);
    }

    public static Specification<Recipe> textSearch(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }

        return (root, query, builder) -> {
            String like = "%" + search.toLowerCase(Locale.ROOT).trim() + "%";

            return builder.like(builder.lower(root.get("title")), like);
        };
    }
}
