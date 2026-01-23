package com.chefsystem.service.impl;

import com.chefsystem.admin.entity.Review;
import com.chefsystem.admin.repository.ReviewRepository;
import com.chefsystem.dto.ChefReviewsDTO;
import com.chefsystem.service.ChefReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChefReviewServiceImpl implements ChefReviewService {

    private final ReviewRepository reviewRepository;

    @Override
    public ChefReviewsDTO getChefReviews(String chefEmail) {
        // 1. Fetch Reviews (Sorted by Date DESC)
        List<Review> reviews = reviewRepository.findByChefAccountEmail(
                chefEmail, Sort.by(Sort.Direction.DESC, "createdAt"));

        // 2. Filter hidden reviews manually if needed, or rely on repository query if
        // updated
        // Here we filter in memory just to be safe if repository returns hidden ones
        List<Review> visibleReviews = reviews.stream()
                .filter(r -> !r.isHidden())
                .toList();

        // 3. Calc Average
        Double avg = reviewRepository.calculateAverageRatingForAccount(chefEmail);
        if (avg == null)
            avg = 0.0;

        // 4. Calc Distribution (1-5 stars)
        List<Object[]> distRaw = reviewRepository.countRatingsByStars(chefEmail);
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
                .totalReviews(visibleReviews.size())
                .ratingDistribution(distribution)
                .reviews(visibleReviews)
                .build();
    }
}
