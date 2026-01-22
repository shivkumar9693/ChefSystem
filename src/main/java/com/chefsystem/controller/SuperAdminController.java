package com.chefsystem.controller;

import com.chefsystem.entity.AuthEventType;
import com.chefsystem.security.AdminUserDetails;
import com.chefsystem.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class SuperAdminController {

  private final SessionRegistry sessionRegistry;
  private final AuditService auditService;

  @GetMapping("/admin/super/sessions")
  public String sessions(Authentication authentication, Model model) {
    List<SessionView> views = new ArrayList<>();
    for (Object principal : sessionRegistry.getAllPrincipals()) {
      if (!(principal instanceof AdminUserDetails aud)) continue;
      for (SessionInformation si : sessionRegistry.getAllSessions(principal, false)) {
        SessionView v = new SessionView();
        v.setEmail(aud.getUsername());
        v.setSessionId(si.getSessionId());
        v.setLastRequest(si.getLastRequest());
        views.add(v);
      }
    }
    model.addAttribute("sessions", views);
    model.addAttribute("me", ((AdminUserDetails) authentication.getPrincipal()).getUsername());
    return "admin/super-sessions";
  }

  @PostMapping("/admin/super/sessions/force-logout")
  public String forceLogout(Authentication authentication,
                            @RequestParam("sessionId") String sessionId,
                            HttpServletRequest request) {
    // FR-ADM-AUTH-16: super admin can force logout other admins
    SessionInformation info = sessionRegistry.getSessionInformation(sessionId);
    if (info != null) {
      Object principal = info.getPrincipal();
      if (principal instanceof AdminUserDetails target) {
        info.expireNow();
        AdminUserDetails me = (AdminUserDetails) authentication.getPrincipal();
        auditService.log(me.getAdminUser(), me.getUsername(), AuthEventType.FORCE_LOGOUT,
            "Forced logout of " + target.getUsername() + " (session " + sessionId + ")", request, request.getSession().getId());
      }
    }
    return "redirect:/admin/super/sessions";
  }

  @Data
  public static class SessionView {
    private String email;
    private String sessionId;
    private java.util.Date lastRequest;
  }
}

