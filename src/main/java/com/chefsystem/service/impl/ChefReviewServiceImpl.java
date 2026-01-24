package com.chefsystem.service.impl;

import com.chefsystem.entity.ChefReview;
import com.chefsystem.repository.ChefReviewRepository;
import com.chefsystem.dto.ChefReviewsDTO;
import com.chefsystem.service.ChefReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChefReviewServiceImpl implements ChefReviewService {

    private final ChefReviewRepository reviewRepository;

    @Override
    public ChefReviewsDTO getChefReviews(String chefEmail) {
        // 1. Fetch Reviews (Sorted by Date DESC)
        List<ChefReview> reviews = reviewRepository.findByChef_EmailOrderByCreatedAtDesc(chefEmail);

        // 2. Calc Average
        Double avg = reviewRepository.calculateAverageRatingByEmail(chefEmail);
        if (avg == null)
            avg = 0.0;

        // 3. Calc Distribution (1-5 stars)
        List<Object[]> distRaw = reviewRepository.countRatingsByStarsByEmail(chefEmail);
        Map<Integer, Long> distribution = new HashMap<>();
        // Initialize 1-5 with 0
        for (int i = 1; i <= 5; i++)
            distribution.put(i, 0L);

        for (Object[] row : distRaw) {
            Integer rating = (Integer) row[0];
            Long count = (Long) row[1];
            if (rating != null)
                distribution.put(rating, count);
        }

        return ChefReviewsDTO.builder()
                .averageRating(avg)
                .totalReviews(reviews.size())
                .ratingDistribution(distribution)
                .reviews(reviews)
                .build();
    }
}
