package com.chefsystem.controller;

import com.chefsystem.security.CustomerUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/customer/support")
@RequiredArgsConstructor
public class CustomerSupportController {

    @GetMapping("/faq")
    public String showFaq(@RequestParam(required = false) String search,
            @AuthenticationPrincipal CustomerUserDetails userDetails,
            Model model) {

        // Mock FAQ data for now
        List<Map<String, String>> faqs = getMockFaqs();

        // Filter by search if provided
        if (search != null && !search.trim().isEmpty()) {
            String searchLower = search.toLowerCase();
            faqs = faqs.stream()
                    .filter(faq -> faq.get("question").toLowerCase().contains(searchLower) ||
                            faq.get("answer").toLowerCase().contains(searchLower))
                    .toList();
        }

        model.addAttribute("faqs", faqs);
        model.addAttribute("searchQuery", search);

        if (userDetails != null && userDetails.getCustomer() != null) {
            model.addAttribute("user", userDetails.getCustomer());
        }

        return "customer/support/faq";
    }

    private List<Map<String, String>> getMockFaqs() {
        List<Map<String, String>> faqs = new ArrayList<>();

        faqs.add(createFaq("How do I book a chef?",
                "Click on 'Find Chefs' in the sidebar, search for chefs in your area, select a chef, choose your date and time, and complete the booking."));

        faqs.add(createFaq("How do I cancel a booking?",
                "Go to 'Bookings' > 'Upcoming', find your booking, and click 'Cancel Booking'. Note: Cancellations must be made at least 24 hours before the booking time."));

        faqs.add(createFaq("When will I receive my refund?",
                "Refunds are processed immediately upon cancellation and typically appear in your account within 5-7 business days."));

        faqs.add(createFaq("How do I pay for a booking?",
                "After creating a booking, you'll be redirected to the payment page. We accept all major credit/debit cards via Razorpay secure payment gateway."));

        faqs.add(createFaq("Can I rate and review a chef?",
                "Yes! After your service is completed, you'll receive a notification to rate and review the chef. You can also access this from your booking history."));

        faqs.add(createFaq("What if the chef doesn't show up?",
                "If a chef doesn't show up, please contact our support team immediately. You'll receive a full refund and we'll take appropriate action."));

        faqs.add(createFaq("How do I change my booking details?",
                "Currently, you cannot modify a booking directly. Please cancel the existing booking and create a new one with the correct details."));

        faqs.add(createFaq("Is my payment information secure?",
                "Yes, all payments are processed through Razorpay, a PCI-DSS compliant payment gateway. We never store your card details."));

        return faqs;
    }

    private Map<String, String> createFaq(String question, String answer) {
        Map<String, String> faq = new HashMap<>();
        faq.put("question", question);
        faq.put("answer", answer);
        return faq;
    }
}
