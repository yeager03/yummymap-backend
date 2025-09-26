package com.yeager.yummymap.dto.review;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewLine {
    private Long reviewId;
    private Long userId;
    private String firstName;
    private String lastName;
    private String avatarUrl;
    private boolean mine;
    private BigDecimal rating;
    private String comment;
    private Instant createdAt;
}
