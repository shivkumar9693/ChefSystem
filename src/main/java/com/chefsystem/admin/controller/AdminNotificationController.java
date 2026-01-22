package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.Notification;
import com.chefsystem.admin.entity.NotificationTemplate;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.admin.service.ChefManagementService;
import com.chefsystem.admin.service.NotificationService;
import com.chefsystem.admin.service.UserManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/notifications")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminNotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChefRepository chefRepository;

    @GetMapping
    public String listNotifications(Model model) {
        model.addAttribute("notifications", notificationService.getNotificationHistory());
        return "admin/notification/list";
    }

    @GetMapping("/send")
    public String sendNotificationForm(Model model) {
        model.addAttribute("notification", new Notification());
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("chefs", chefRepository.findAll());
        return "admin/notification/send";
    }

    @PostMapping("/send")
    public String sendNotification(@ModelAttribute Notification notification, RedirectAttributes redirectAttributes) {
        notificationService.createNotification(notification);
        redirectAttributes.addFlashAttribute("successMessage", "Notification sent successfully.");
        return "redirect:/admin/notifications";
    }

    @PostMapping("/{id}/retry")
    public String retryNotification(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        notificationService.retryNotification(id);
        redirectAttributes.addFlashAttribute("successMessage", "Notification retry initiated.");
        return "redirect:/admin/notifications";
    }

    // Template Management
    @GetMapping("/templates")
    public String listTemplates(Model model) {
        model.addAttribute("templates", notificationService.getAllTemplates());
        return "admin/notification/templates";
    }

    @GetMapping("/templates/new")
    public String newTemplateForm(Model model) {
        model.addAttribute("template", new NotificationTemplate());
        return "admin/notification/template-form";
    }

    @GetMapping("/templates/{id}/edit")
    public String editTemplateForm(@PathVariable Long id, Model model) {
        model.addAttribute("template", notificationService.getAllTemplates().stream()
                .filter(t -> t.getId().equals(id))
                .findFirst()
                .orElseThrow());
        return "admin/notification/template-form";
    }

    @PostMapping("/templates/save")
    public String saveTemplate(@ModelAttribute NotificationTemplate template, RedirectAttributes redirectAttributes) {
        notificationService.saveTemplate(template);
        redirectAttributes.addFlashAttribute("successMessage", "Template saved successfully.");
        return "redirect:/admin/notifications/templates";
    }

    @PostMapping("/templates/{id}/delete")
    public String deleteTemplate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        notificationService.deleteTemplate(id);
        redirectAttributes.addFlashAttribute("successMessage", "Template deleted.");
        return "redirect:/admin/notifications/templates";
    }
}
