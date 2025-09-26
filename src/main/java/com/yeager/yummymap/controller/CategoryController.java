package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.category.CategoryChildrenResponse;
import com.yeager.yummymap.dto.category.CategoryTreeResponse;
import com.yeager.yummymap.service.CategoryService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<CategoryTreeResponse> getCategoryTree() {
        CategoryTreeResponse categoryTree = categoryService.getCategoryTree();

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(categoryTree);
    }

    @GetMapping("/children")
    public ResponseEntity<CategoryChildrenResponse> getChildren(
            @RequestParam("parentId")
            @NotNull(message = "{category.children.parentId.notNull}")
            @Positive(message = "{category.children.parentId.positive}")
            Long parentId
    ) {
        CategoryChildrenResponse children = categoryService.getChildren(parentId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(children);
    }
}
