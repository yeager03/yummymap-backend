package com.yeager.yummymap.repository.projection;

public interface CategoryPath{
    Long getRecipeId();

    String getParentSlug();

    String getParentTitle();

    String getLeafSlug();

    String getLeafTitle();
}
