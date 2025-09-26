package com.yeager.yummymap.dto.favorite;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteListQueryParams {
    @Min(value = 1, message = "{recipes.list.page.min}")
    private Integer page = 1;

    @Min(value = 1, message = "{recipes.list.limit.min}")
    @Max(value = 100, message = "{recipes.list.limit.max}")
    private Integer limit = 10;
}
