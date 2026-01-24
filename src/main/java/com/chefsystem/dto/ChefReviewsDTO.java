package com.chefsystem.dto;

import com.chefsystem.entity.ChefReview;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ChefReviewsDTO {
    private Double averageRating;
    private Integer totalReviews;
    private Map<Integer, Long> ratingDistribution; // 5 -> 10, 4 -> 5, etc.
    private List<ChefReview> reviews;
}
