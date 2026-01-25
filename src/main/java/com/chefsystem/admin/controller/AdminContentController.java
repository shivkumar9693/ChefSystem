package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.FAQ;
import com.chefsystem.admin.entity.Banner;
import com.chefsystem.admin.service.ContentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/content")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminContentController {

    @Autowired
    private ContentService contentService;

    // FAQ Management
    @GetMapping("/faqs")
    public String listFAQs(Model model) {
        model.addAttribute("faqs", contentService.getAllFAQs());
        return "admin/content/faqs";
    }

    @GetMapping("/faqs/new")
    public String newFAQForm(Model model) {
        model.addAttribute("faq", new FAQ());
        return "admin/content/faq-form";
    }

    @GetMapping("/faqs/{id}/edit")
    public String editFAQForm(@PathVariable Long id, Model model) {
        model.addAttribute("faq", contentService.getFAQById(id));
        return "admin/content/faq-form";
    }

    @PostMapping("/faqs/save")
    public String saveFAQ(@ModelAttribute FAQ faq, RedirectAttributes redirectAttributes) {
        contentService.saveFAQ(faq);
        redirectAttributes.addFlashAttribute("successMessage", "FAQ saved successfully.");
        return "redirect:/admin/content/faqs";
    }

    @PostMapping("/faqs/{id}/delete")
    public String deleteFAQ(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.deleteFAQ(id);
        redirectAttributes.addFlashAttribute("successMessage", "FAQ deleted.");
        return "redirect:/admin/content/faqs";
    }

    // Banner Management
    @GetMapping("/banners")
    public String listBanners(Model model) {
        model.addAttribute("banners", contentService.getAllBanners());
        return "admin/content/banners";
    }

    @GetMapping("/banners/new")
    public String newBannerForm(Model model) {
        model.addAttribute("banner", new Banner());
        return "admin/content/banner-form";
    }

    @GetMapping("/banners/{id}/edit")
    public String editBannerForm(@PathVariable Long id, Model model) {
        model.addAttribute("banner", contentService.getBannerById(id));
        return "admin/content/banner-form";
    }

    @PostMapping("/banners/save")
    public String saveBanner(@ModelAttribute Banner banner, RedirectAttributes redirectAttributes) {
        contentService.saveBanner(banner);
        redirectAttributes.addFlashAttribute("successMessage", "Banner saved successfully.");
        return "redirect:/admin/content/banners";
    }

    @PostMapping("/banners/{id}/delete")
    public String deleteBanner(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.deleteBanner(id);
        redirectAttributes.addFlashAttribute("successMessage", "Banner deleted.");
        return "redirect:/admin/content/banners";
    }

    // Content Pages Management (FR-9.1.3 - FR-9.1.5)
    @GetMapping("/pages")
    public String listContentPages(Model model) {
        model.addAttribute("pages", contentService.getAllContentPages());
        return "admin/content/pages";
    }

    @GetMapping("/pages/{key}/edit")
    public String editContentPage(@PathVariable String key, Model model) {
        model.addAttribute("page", contentService.getContentPageByKey(key));
        model.addAttribute("history", contentService.getVersionHistory(key));
        return "admin/content/page-form";
    }

    @PostMapping("/pages/save")
    public String saveContentPage(@ModelAttribute com.chefsystem.admin.entity.ContentPage page,
            RedirectAttributes redirectAttributes) {
        contentService.saveContentPage(page);
        redirectAttributes.addFlashAttribute("successMessage",
                "Content page '" + page.getPageKey() + "' saved successfully.");
        return "redirect:/admin/content/pages";
    }

    @PostMapping("/pages/{id}/publish")
    public String publishPage(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.publishContentPage(id);
        redirectAttributes.addFlashAttribute("successMessage", "Page published.");
        return "redirect:/admin/content/pages";
    }

    @PostMapping("/pages/{id}/unpublish")
    public String unpublishPage(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.unpublishContentPage(id);
        redirectAttributes.addFlashAttribute("successMessage", "Page unpublished.");
        return "redirect:/admin/content/pages";
    }
}
