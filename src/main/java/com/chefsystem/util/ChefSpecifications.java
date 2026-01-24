package com.chefsystem.util;

import com.chefsystem.entity.ChefAccount;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ChefSpecifications {

    public static Specification<ChefAccount> filterChefs(String query, String cuisine, BigDecimal minPrice,
            BigDecimal maxPrice, String locationText) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Text Search (Name or Bio)
            if (query != null && !query.trim().isEmpty()) {
                String likePattern = "%" + query.toLowerCase() + "%";
                Predicate namePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("fullName")),
                        likePattern);
                Predicate bioPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("bio")), likePattern);
                predicates.add(criteriaBuilder.or(namePredicate, bioPredicate));
            }

            // 2. Cuisine Filter (Specialties)
            if (cuisine != null && !cuisine.trim().isEmpty()) {
                String likePattern = "%" + cuisine.toLowerCase() + "%";
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("specialties")), likePattern));
            }

            // 3. Price Range
            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("hourlyRate"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("hourlyRate"), maxPrice));
            }

            // 4. Location Text Filter (City or Country)
            if (locationText != null && !locationText.trim().isEmpty()) {
                String likePattern = "%" + locationText.toLowerCase() + "%";
                Predicate cityPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("city")), likePattern);
                Predicate countryPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("country")),
                        likePattern);
                predicates.add(criteriaBuilder.or(cityPredicate, countryPredicate));
            }

            // Only Active Accounts
            // predicates.add(criteriaBuilder.equal(root.get("accountStatus"),
            // ChefStatus.ACTIVE));

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
