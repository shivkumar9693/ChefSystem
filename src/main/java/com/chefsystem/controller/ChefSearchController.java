package com.chefsystem.controller;

import com.chefsystem.dto.search.ChefFilterDTO;
import com.chefsystem.dto.search.ChefSearchResultDTO;
import com.chefsystem.service.ChefSearchService;
import com.chefsystem.service.CustomerLocationService;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.entity.Customer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class ChefSearchController {

    private final ChefSearchService chefSearchService;
    private final CustomerLocationService customerLocationService;

    @GetMapping("/browse-chefs")
    public String browseChefs(@AuthenticationPrincipal CustomerUserDetails userDetails,
            @ModelAttribute ChefFilterDTO filter,
            Model model) {

        // Auto-fill location if not provided in filter but exists in profile
        if (userDetails != null && (filter.getLatitude() == null || filter.getLongitude() == null)) {
            Customer customer = customerLocationService.getCustomer(userDetails.getCustomer().getId());
            if (customer.getLatitude() != null && customer.getLongitude() != null) {
                filter.setLatitude(customer.getLatitude());
                filter.setLongitude(customer.getLongitude());
            }
        }

        List<ChefSearchResultDTO> chefs = chefSearchService.searchChefs(filter);

        model.addAttribute("chefs", chefs);
        model.addAttribute("filter", filter);
        model.addAttribute("user", userDetails != null ? userDetails.getCustomer() : null);

        return "customer/search/browse";
    }
}
