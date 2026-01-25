package com.chefsystem.service.impl;

import com.chefsystem.service.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {

  private final JavaMailSender mailSender;

  @org.springframework.beans.factory.annotation.Value("${spring.mail.username:noreply@chefsystem.com}")
  private String fromEmail;

  @Override
  public void send(String to, String subject, String textBody) {
    // Production-ready path: configure SMTP_* env vars. For local dev, you can use
    // MailHog or similar.
    if (!StringUtils.hasText(to))
      return;
    try {
      SimpleMailMessage msg = new SimpleMailMessage();
      msg.setFrom(fromEmail);
      msg.setTo(to);
      msg.setSubject(subject);
      msg.setText(textBody);
      mailSender.send(msg);
    } catch (Exception e) {
      // Keep module runnable even if SMTP isn't configured; logs still preserve OTP
      // workflows locally.
      log.warn("Email send failed (to={}, subject={}). Configure SMTP_* env vars for real delivery. Body:\n{}",
          to, subject, textBody, e);
    }
  }
}
