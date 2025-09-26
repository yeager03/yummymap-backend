package com.yeager.yummymap.dto.review;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateReviewRequest {
    @DecimalMax(value = "5.0", message = "{review.rating.range}")
    @DecimalMin(value = "1.0", message = "{review.rating.range}")
    @Digits(integer = 1, fraction = 1)
    private BigDecimal rating;

    @Size(max = 500, message = "{review.comment.size}")
    @NotBlank(message = "{review.comment.notBlank}")
    private String comment;
}
