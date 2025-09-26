package com.yeager.yummymap.repository.projection;

public interface CategoryTreeRow {
    Long getParentId();

    String getParentSlug();

    String getParentTitle();

    Long getChildId();

    String getChildSlug();

    String getChildTitle();

    Long getRecipesCount();
}
