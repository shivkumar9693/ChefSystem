package com.chefsystem.controller;

import com.chefsystem.config.AppProperties;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class SessionMetaAdvice {

  private final AppProperties props;

  public SessionMetaAdvice(AppProperties props) {
    this.props = props;
  }

  @ModelAttribute("sessionTimeoutWarningSeconds")
  public Integer warningSeconds() {
    return props.getSecurity().getSession().getTimeoutWarningSeconds();
  }

  @ModelAttribute("sessionTimeoutAtEpochMs")
  public Long sessionTimeoutAtEpochMs(Authentication auth, HttpSession session) {
    if (auth == null || session == null)
      return null;
    int max = session.getMaxInactiveInterval(); // seconds
    long lastAccessed = session.getLastAccessedTime(); // ms epoch
    return lastAccessed + (max * 1000L);
  }

  @ModelAttribute("supportEmail")
  public String supportEmail() {
    return props.getSeed().getSuperAdminEmail();
  }
}
