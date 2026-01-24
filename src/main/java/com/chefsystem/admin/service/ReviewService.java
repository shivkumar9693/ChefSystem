package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.Chef;
import com.chefsystem.admin.entity.ModerationLog;
import com.chefsystem.admin.entity.Review;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.ModerationLogRepository;
import com.chefsystem.admin.repository.ReviewRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.ChefReviewRepository;
import com.chefsystem.security.AdminUserDetails;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository adminUserRepository;
    private final ModerationLogRepository moderationLogRepository;
    private final ChefRepository chefRepository;
    private final ChefReviewRepository chefReviewRepository;
    private final ChefAccountRepository chefAccountRepository;

    // FR-7.1.1, FR-7.1.3, FR-7.1.4 View & Filter
    public List<Review> getAllReviews(Long chefId, Integer rating) {
        // 1. Fetch Admin Side Reviews
        List<Review> adminReviews = reviewRepository.findAll((Specification<Review>) (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (chefId != null)
                predicates.add(cb.equal(root.get("chef").get("id"), chefId));
            if (rating != null)
                predicates.add(cb.equal(root.get("rating"), rating));
            query.orderBy(cb.desc(root.get("createdAt")));
            return cb.and(predicates.toArray(new Predicate[0]));
        });

        // 2. Fetch App Side Reviews and Convert
        List<com.chefsystem.entity.ChefReview> appReviews = chefReviewRepository.findAll();
        List<Review> converted = new ArrayList<>();

        for (com.chefsystem.entity.ChefReview ar : appReviews) {
            // Check if this review is already in the synced list (by booking ID)
            boolean alreadyIn = adminReviews.stream()
                    .anyMatch(r -> r.getBooking() != null && r.getBooking().getId().equals(ar.getBooking().getId()));

            if (!alreadyIn) {
                // Filter by rating if applicable
                if (rating != null && !ar.getRating().equals(rating))
                    continue;

                // Filter by chefId if applicable
                // Note: This requires finding the Admin Chef for the App ChefAccount
                if (chefId != null) {
                    com.chefsystem.admin.entity.Chef adminChef = chefRepository.findById(chefId).orElse(null);
                    if (adminChef == null || adminChef.getUser() == null ||
                            !adminChef.getUser().getEmail().equalsIgnoreCase(ar.getChef().getEmail())) {
                        continue;
                    }
                }

                Review r = new Review();
                // Mock a User for the UI
                com.chefsystem.admin.entity.User author = new com.chefsystem.admin.entity.User();
                author.setFullName(ar.getCustomer().getFullName() + " (App)");
                author.setEmail(ar.getCustomer().getEmail());
                r.setUser(author);

                r.setComment(ar.getComment());
                r.setRating(ar.getRating());
                r.setCreatedAt(ar.getCreatedAt());
                r.setBooking(ar.getBooking());

                // Try to link the Chef for UI display
                adminUserRepository.findByEmail(ar.getChef().getEmail()).ifPresent(chefUser -> {
                    com.chefsystem.admin.entity.Chef ac = chefRepository.findByUserId(chefUser.getId());
                    r.setChef(ac);
                });

                converted.add(r);
            }
        }

        adminReviews.addAll(converted);
        adminReviews.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));

        return adminReviews;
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
