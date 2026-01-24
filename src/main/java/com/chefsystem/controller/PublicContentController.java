package com.chefsystem.controller;

import com.chefsystem.admin.entity.ContentPage;
import com.chefsystem.admin.service.ContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/legal")
@RequiredArgsConstructor
public class PublicContentController {

    private final ContentService contentService;

    @GetMapping("/{key}")
    public String viewPage(@PathVariable String key, Model model) {
        ContentPage page = contentService.getContentPageByKey(key);

        // Ensure we only show published pages unless specifically handled
        if (page == null || (page.getId() == null && !page.isPublished())) {
            return "redirect:/";
        }

        model.addAttribute("page", page);
        return "public/content-page";
    }

    @GetMapping("/faq")
    public String viewFaq(@org.springframework.web.bind.annotation.RequestParam(required = false) String search, Model model) {
        java.util.List<com.chefsystem.admin.entity.FAQ> faqs = contentService.getAllFAQs();

        if (search != null && !search.trim().isEmpty()) {
            String searchLower = search.toLowerCase();
            faqs = faqs.stream()
                    .filter(faq -> faq.getQuestion().toLowerCase().contains(searchLower) ||
                            faq.getAnswer().toLowerCase().contains(searchLower))
                    .toList();
        }

        model.addAttribute("faqs", faqs);
        model.addAttribute("searchQuery", search);
        return "public/faq";
    }
}
