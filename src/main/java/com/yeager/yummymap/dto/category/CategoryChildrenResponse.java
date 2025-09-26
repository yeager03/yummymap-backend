package com.yeager.yummymap.dto.category;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryChildrenResponse {
    private Long parentId;
    private String parentSlug;
    private String parentTitle;
    private List<CategoryTreeResponse.ChildItem> children;
}
