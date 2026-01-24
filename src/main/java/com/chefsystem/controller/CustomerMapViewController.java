package com.chefsystem.controller;

import com.chefsystem.entity.Customer;
import com.chefsystem.security.CustomerUserDetails;
import com.chefsystem.service.CustomerLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerMapViewController {

    private final CustomerLocationService customerLocationService;

    @GetMapping("/map-search")
    public String showMapSearch(@AuthenticationPrincipal CustomerUserDetails userDetails, Model model) {
        Customer customer = customerLocationService.getCustomer(userDetails.getCustomer().getId());
        model.addAttribute("customer", customer);
        // Pass a (mock) Maps API Key if simulating, or env var
        model.addAttribute("googleMapsApiKey", "YOUR_GOOGLE_MAPS_API_KEY");
        return "customer/map/search";
    }
}
