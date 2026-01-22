package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Cuisine;
import com.chefsystem.admin.service.ContentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/content/cuisines")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminCuisineController {

    @Autowired
    private ContentService contentService;

    @GetMapping
    public String listCuisines(Model model) {
        model.addAttribute("cuisines", contentService.getAllCuisines());
        return "admin/content/cuisines";
    }

    @GetMapping("/new")
    public String newCuisineForm(Model model) {
        model.addAttribute("cuisine", new Cuisine());
        return "admin/content/cuisine-form";
    }

    @GetMapping("/{id}/edit")
    public String editCuisineForm(@PathVariable Long id, Model model) {
        model.addAttribute("cuisine", contentService.getCuisineById(id));
        return "admin/content/cuisine-form";
    }

    @PostMapping("/save")
    public String saveCuisine(@ModelAttribute Cuisine cuisine, RedirectAttributes redirectAttributes) {
        contentService.saveCuisine(cuisine);
        redirectAttributes.addFlashAttribute("successMessage", "Cuisine saved successfully.");
        return "redirect:/admin/content/cuisines";
    }

    @PostMapping("/{id}/delete")
    public String deleteCuisine(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        contentService.deleteCuisine(id);
        redirectAttributes.addFlashAttribute("successMessage", "Cuisine deleted.");
        return "redirect:/admin/content/cuisines";
    }
}
