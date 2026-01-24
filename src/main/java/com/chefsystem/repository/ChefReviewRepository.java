package com.chefsystem.repository;

import com.chefsystem.entity.ChefReview;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChefReviewRepository extends JpaRepository<ChefReview, Long> {
    Page<ChefReview> findByChefId(Long chefId, Pageable pageable);

    @Query("SELECT AVG(r.rating) FROM ChefReview r WHERE r.chef.id = :chefId")
    Double getAverageRating(@Param("chefId") Long chefId);

    long countByChefId(Long chefId);

    java.util.Optional<ChefReview> findByBooking_Id(Long bookingId);

    java.util.List<ChefReview> findByCustomerId(Long customerId);

    java.util.List<ChefReview> findByChef_EmailOrderByCreatedAtDesc(String email);

    @Query("SELECT AVG(r.rating) FROM ChefReview r WHERE r.chef.email = :email")
    Double calculateAverageRatingByEmail(@Param("email") String email);

    @Query("SELECT r.rating, COUNT(r) FROM ChefReview r WHERE r.chef.email = :email GROUP BY r.rating")
    List<Object[]> countRatingsByStarsByEmail(@Param("email") String email);
}
