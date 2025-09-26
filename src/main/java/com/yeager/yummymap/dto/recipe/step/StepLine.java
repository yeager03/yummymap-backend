package com.yeager.yummymap.dto.recipe.step;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepLine {
    private Integer number;
    private String text;
    private String imageUrl;
}
