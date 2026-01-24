package com.chefsystem.controller;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefReview;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.ChefReviewRepository;
import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerChefProfileController {

    private final ChefAccountRepository chefAccountRepository;
    private final ChefReviewRepository chefReviewRepository;

    @GetMapping("/chef/{id}")
    public String viewChefProfile(@PathVariable Long id,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            Model model) {
        ChefAccount chef = chefAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        // Get reviews with pagination
        Pageable pageable = PageRequest.of(0, 10);
        Page<ChefReview> reviews = chefReviewRepository.findByChefId(id, pageable);

        // Get average rating and count
        Double avgRating = chefReviewRepository.getAverageRating(id);
        long reviewCount = chefReviewRepository.countByChefId(id);

        model.addAttribute("chef", chef);
        model.addAttribute("reviews", reviews.getContent());
        model.addAttribute("averageRating", avgRating != null ? avgRating : 0.0);
        model.addAttribute("reviewCount", reviewCount);
        model.addAttribute("user", userDetails.getCustomer());

        return "customer/chef/profile";
    }
}
