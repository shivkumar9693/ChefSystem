package com.chefsystem.service;

import com.chefsystem.dto.ChefReviewsDTO;

public interface ChefReviewService {
    ChefReviewsDTO getChefReviews(String chefEmail);
}
