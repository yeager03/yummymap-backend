package com.yeager.yummymap.dto.category;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryTreeResponse {
    private List<ParentItem> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParentItem {
        private Long parentId;
        private String parentSlug;
        private String parentTitle;
        private List<ChildItem> children;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChildItem {
        private Long categoryId;
        private String slug;
        private String title;
        private Long recipesCount;
    }
}
