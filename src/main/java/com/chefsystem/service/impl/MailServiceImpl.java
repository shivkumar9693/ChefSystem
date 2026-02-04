package com.chefsystem.service.impl;

import com.chefsystem.service.MailService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {

  private final JavaMailSender mailSender;

  @org.springframework.beans.factory.annotation.Value("${spring.mail.properties.mail.from:noreply@chefservice.in}")
  private String fromEmail;

  @Override
  public void send(String to, String subject, String textBody) {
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
      log.warn("Email send failed (to={}, subject={}). Body:\n{}", to, subject, textBody, e);
    }
  }

  @Override
  public void sendHtml(String to, String subject, String htmlBody) {
    if (!StringUtils.hasText(to))
      return;
    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
      helper.setFrom(fromEmail);
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(htmlBody, true);
      mailSender.send(message);
    } catch (Exception e) {
      log.warn("HTML Email send failed (to={}, subject={}). Body:\n{}", to, subject, htmlBody, e);
    }
  }
}
