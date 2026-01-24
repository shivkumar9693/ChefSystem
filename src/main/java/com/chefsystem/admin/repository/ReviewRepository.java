package com.chefsystem.admin.repository;

import com.chefsystem.admin.entity.Review;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long>, JpaSpecificationExecutor<Review> {

    // FR-7.1.9 Recalculate Average Rating
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.chef.id = :chefId AND r.hidden = false")
    Double calculateAverageRating(@Param("chefId") Long chefId);

    long countByChefId(Long chefId);

    // For Chef Dashboard (New Identity)
    List<Review> findByChefAccountEmail(String email, Sort sort);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.chefAccount.email = :email AND r.hidden = false")
    Double calculateAverageRatingForAccount(@Param("email") String email);

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.chefAccount.email = :email AND r.hidden = false GROUP BY r.rating")
    List<Object[]> countRatingsByStars(@Param("email") String email);

    java.util.Optional<Review> findByBooking_Id(Long bookingId);
}
