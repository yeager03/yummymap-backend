package com.yeager.yummymap.service.impl;

import com.yeager.yummymap.dto.category.CategoryChildrenResponse;
import com.yeager.yummymap.dto.category.CategoryTreeResponse;
import com.yeager.yummymap.repository.CategoryRepository;
import com.yeager.yummymap.repository.projection.CategoryChildRow;
import com.yeager.yummymap.repository.projection.CategoryTreeRow;
import com.yeager.yummymap.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    public CategoryTreeResponse getCategoryTree() {
        List<CategoryTreeRow> rows = categoryRepository.fetchCategoryTree();
        Map<Long, CategoryTreeResponse.ParentItem> parents = new LinkedHashMap<>();

        for (CategoryTreeRow row : rows) {
            CategoryTreeResponse.ParentItem parent = parents.computeIfAbsent(
                    row.getParentId(),
                    id -> new CategoryTreeResponse.ParentItem(
                            row.getParentId(),
                            row.getParentSlug(),
                            row.getParentTitle(),
                            new ArrayList<>()
                    )
            );

            if (row.getChildId() != null) {
                parent.getChildren().add(new CategoryTreeResponse.ChildItem(
                        row.getChildId(),
                        row.getChildSlug(),
                        row.getChildTitle(),
                        Optional.ofNullable(row.getRecipesCount()).orElse(0L)
                ));
            }
        }

        return new CategoryTreeResponse(new ArrayList<>(parents.values()));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryChildrenResponse getChildren(Long parentId) {
        List<CategoryChildRow> rows = categoryRepository.fetchChildrenWithCounts(parentId);

        if (rows.isEmpty()) {
            return new CategoryChildrenResponse(parentId, null, null, List.of());
        }

        CategoryChildRow first = rows.getFirst();
        List<CategoryTreeResponse.ChildItem> children = rows
                .stream()
                .map(r -> new CategoryTreeResponse.ChildItem(
                        r.getCategoryId(), r.getSlug(), r.getTitle(),
                        Optional.ofNullable(r.getRecipesCount()).orElse(0L)
                ))
                .toList();

        return new CategoryChildrenResponse(first.getParentId(), first.getParentSlug(), first.getParentTitle(), children);
    }
}
