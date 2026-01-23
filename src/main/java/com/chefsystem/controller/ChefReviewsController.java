package com.chefsystem.controller;

import com.chefsystem.service.ChefDashboardService;
import com.chefsystem.service.ChefReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/chef")
@RequiredArgsConstructor
public class ChefReviewsController {

    private final ChefReviewService reviewService;
    private final ChefDashboardService dashboardService;

    @GetMapping("/reviews")
    public String viewReviews(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();

        model.addAttribute("chef", dashboardService.getChefProfile(email));
        model.addAttribute("reviewsData", reviewService.getChefReviews(email));

        return "chef/reviews";
    }
}
