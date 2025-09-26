package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.category.CategoryChildrenResponse;
import com.yeager.yummymap.dto.category.CategoryTreeResponse;

public interface CategoryService {
    CategoryTreeResponse getCategoryTree();

    CategoryChildrenResponse getChildren(Long parentId);
}
