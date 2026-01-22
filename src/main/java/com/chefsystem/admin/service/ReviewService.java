package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.Chef;
import com.chefsystem.admin.entity.ModerationLog;
import com.chefsystem.admin.entity.Review;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.ModerationLogRepository;
import com.chefsystem.admin.repository.ReviewRepository;
import com.chefsystem.security.AdminUserDetails;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ModerationLogRepository moderationLogRepository;

    @Autowired
    private ChefRepository chefRepository;

    // FR-7.1.1, FR-7.1.3, FR-7.1.4 View & Filter
    public List<Review> getAllReviews(Long chefId, Integer rating) {
        return reviewRepository.findAll((Specification<Review>) (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (chefId != null)
                predicates.add(cb.equal(root.get("chef").get("id"), chefId));
            if (rating != null)
                predicates.add(cb.equal(root.get("rating"), rating));
            query.orderBy(cb.desc(root.get("createdAt")));
            return cb.and(predicates.toArray(new Predicate[0]));
        });
    }

    public Review getReviewById(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> new RuntimeException("Review not found"));
    }

    // FR-7.1.5 Hide Review
    public void hideReview(Long id, String reason) {
        Review review = getReviewById(id);
        review.setHidden(true);
        review.setModerationReason(reason);
        review.setModeratedAt(LocalDateTime.now());
        reviewRepository.save(review);

        logModeration(review, "HIDE", reason);
        updateChefRating(review.getChef());
    }

    // FR-7.1.6 Delete Review
    public void deleteReview(Long id, String reason) {
        Review review = getReviewById(id);
        Chef chef = review.getChef();

        // Log before delete
        logModeration(review, "DELETE", reason);

        reviewRepository.delete(review);
        updateChefRating(chef);
    }

    // FR-7.1.7 Flag Fake
    public void flagReview(Long id, String reason) {
        Review review = getReviewById(id);
        review.setFlagged(true);
        review.setModerationReason(reason);
        review.setModeratedAt(LocalDateTime.now());
        reviewRepository.save(review);

        logModeration(review, "FLAG_FAKE", reason);
    }

    // FR-7.1.8 Manual Adjustment
    public void adjustRating(Long id, int newRating, String reason) {
        Review review = getReviewById(id);
        int old = review.getRating();
        review.setRating(newRating);
        review.setModerationReason(reason + " (Adjusted from " + old + " to " + newRating + ")");
        review.setModeratedAt(LocalDateTime.now());
        reviewRepository.save(review);

        logModeration(review, "ADJUST_RATING", reason);
        updateChefRating(review.getChef());
    }

    // FR-7.1.9 Recalculate Average
    private void updateChefRating(Chef chef) {
        Double avg = reviewRepository.calculateAverageRating(chef.getId());
        if (avg == null)
            avg = 0.0;
        // Assuming Chef entity has a rating field, might need to add it or update it
        // chef.setRating(avg);
        // chefRepository.save(chef);
    }

    private void logModeration(Review review, String action, String reason) {
        ModerationLog log = new ModerationLog();
        // If deleting, set review to null or keep basic info in snapshot
        if (!"DELETE".equals(action)) {
            log.setReview(review);
        }
        log.setAction(action);
        log.setReason(reason);
        log.setOriginalContentSnapshot("Rating: " + review.getRating() + ", Comment: " + review.getComment());

        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                log.setAdminUsername(((AdminUserDetails) principal).getUsername());
            } else {
                log.setAdminUsername("System");
            }
        } catch (Exception e) {
            log.setAdminUsername("System");
        }

        moderationLogRepository.save(log);
    }
}
