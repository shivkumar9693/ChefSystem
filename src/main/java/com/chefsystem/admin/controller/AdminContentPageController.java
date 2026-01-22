package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.ContentPage;
import com.chefsystem.admin.service.ContentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/content/pages")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminContentPageController {

    @Autowired
    private ContentService contentService;

    @GetMapping
    public String listPages(Model model) {
        model.addAttribute("pages", contentService.getAllContentPages());
        return "admin/content/pages";
    }

    @GetMapping("/{pageKey}/edit")
    public String editPage(@PathVariable String pageKey, Model model) {
        model.addAttribute("page", contentService.getContentPageByKey(pageKey));
        model.addAttribute("versions", contentService.getVersionHistory(pageKey));
        return "admin/content/page-form";
    }

    @PostMapping("/save")
    public String savePage(@ModelAttribute ContentPage page, RedirectAttributes redirectAttributes) {
        contentService.saveContentPage(page);
        redirectAttributes.addFlashAttribute("successMessage", "Content saved successfully.");
        return "redirect:/admin/content/pages";
    }

    @PostMapping("/{id}/publish")
    public String publishPage(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.publishContentPage(id);
        redirectAttributes.addFlashAttribute("successMessage", "Content published.");
        return "redirect:/admin/content/pages";
    }

    @PostMapping("/{id}/unpublish")
    public String unpublishPage(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.unpublishContentPage(id);
        redirectAttributes.addFlashAttribute("successMessage", "Content unpublished.");
        return "redirect:/admin/content/pages";
    }
}
