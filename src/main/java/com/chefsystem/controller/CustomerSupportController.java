package com.chefsystem.controller;

import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/customer/support")
@RequiredArgsConstructor
public class CustomerSupportController {

        private final com.chefsystem.admin.service.ContentService contentService;

        @GetMapping("/faq")
        public String showFaq(@RequestParam(required = false) String search,
                        @AuthenticationPrincipal CustomerUserDetails userDetails,
                        Model model) {

                List<com.chefsystem.admin.entity.FAQ> faqs = contentService.getAllFAQs();

                // Filter by search if provided
                if (search != null && !search.trim().isEmpty()) {
                        String searchLower = search.toLowerCase();
                        faqs = faqs.stream()
                                        .filter(faq -> faq.getQuestion().toLowerCase().contains(searchLower) ||
                                                        faq.getAnswer().toLowerCase().contains(searchLower))
                                        .toList();
                }

                model.addAttribute("faqs", faqs);
                model.addAttribute("searchQuery", search);

                if (userDetails != null && userDetails.getCustomer() != null) {
                        model.addAttribute("user", userDetails.getCustomer());
                }

                return "customer/support/faq";
        }
}
