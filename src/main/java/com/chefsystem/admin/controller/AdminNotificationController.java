package com.chefsystem.admin.controller;

import com.chefsystem.admin.entity.AdminNotification;
import com.chefsystem.admin.entity.NotificationTemplate;
import com.chefsystem.admin.repository.ChefRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.admin.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @GetMapping("/send")
    public String sendNotificationForm(Model model) {
        model.addAttribute("notification", new AdminNotification());

        try {
            List<Map<String, Object>> userList = userRepository.findAll().stream()
                    .map(u -> Map.of(
                            "id", (Object) u.getId(),
                            "fullName", u.getFullName() != null ? u.getFullName() : "",
                            "email", u.getEmail()))
                    .collect(Collectors.toList());

            List<Map<String, Object>> chefList = chefRepository.findAll().stream().map(c -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", c.getId());
                if (c.getUser() != null) {
                    map.put("user", Map.of(
                            "fullName", c.getUser().getFullName() != null ? c.getUser().getFullName() : "",
                            "email", c.getUser().getEmail() != null ? c.getUser().getEmail() : ""));
                }
                map.put("specialty", c.getSpecialty() != null ? c.getSpecialty() : "");
                return map;
            }).collect(Collectors.toList());

            model.addAttribute("usersJson", objectMapper.writeValueAsString(userList));
            model.addAttribute("chefsJson", objectMapper.writeValueAsString(chefList));
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("usersJson", "[]");
            model.addAttribute("chefsJson", "[]");
        }

        return "admin/notification/send";
    }

    @PostMapping("/send")
    public String sendNotification(@ModelAttribute AdminNotification notification,
            RedirectAttributes redirectAttributes) {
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
