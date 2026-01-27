package com.chefsystem.controller;

import com.chefsystem.admin.entity.Dispute;
import com.chefsystem.admin.repository.DisputeRepository;
import com.chefsystem.admin.service.DisputeService;
import com.chefsystem.security.ChefUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/chef/disputes")
@RequiredArgsConstructor
public class ChefDisputeController {

    private final DisputeService disputeService;
    private final DisputeRepository disputeRepository;

    @GetMapping
    public String listDisputes(@AuthenticationPrincipal ChefUserDetails userDetails, Model model) {
        List<Dispute> disputes = disputeRepository.findByBooking_Chef_Email(userDetails.getUsername());
        model.addAttribute("disputes", disputes);
        return "chef/dispute/list";
    }

    @GetMapping("/{id}")
    public String viewDispute(@PathVariable Long id, @AuthenticationPrincipal ChefUserDetails userDetails,
            Model model) {
        Dispute dispute = disputeService.getDisputeById(id);

        // Security check
        if (!dispute.getBooking().getChef().getEmail().equals(userDetails.getUsername())) {
            return "redirect:/chef/disputes?error=unauthorized";
        }

        model.addAttribute("dispute", dispute);
        return "chef/dispute/detail";
    }

    @PostMapping("/{id}/respond")
    public String respondToDispute(@PathVariable Long id,
            @RequestParam String response,
            @AuthenticationPrincipal ChefUserDetails userDetails,
            RedirectAttributes ra) {
        try {
            disputeService.submitChefResponse(id, userDetails.getUsername(), response);
            ra.addFlashAttribute("success", "Your explanation has been submitted and will be reviewed by admin.");
            return "redirect:/chef/disputes/" + id;
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Failed to submit response: " + e.getMessage());
            return "redirect:/chef/disputes/" + id;
        }
    }
}
