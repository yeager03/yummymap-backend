package com.yeager.yummymap.dto.api;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> items;
    private PageMeta pageMeta;
    private Map<String, Object> filters;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageMeta {
        private Integer page;
        private Integer limit;
        private Long totalPages;
        private Long totalElements;
    }
}
