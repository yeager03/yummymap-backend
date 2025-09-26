package com.yeager.yummymap.repository.projection;

public interface CategoryChildRow {
    Long getCategoryId();

    String getSlug();

    String getTitle();

    Long getRecipesCount();

    Long getParentId();

    String getParentSlug();

    String getParentTitle();
}
