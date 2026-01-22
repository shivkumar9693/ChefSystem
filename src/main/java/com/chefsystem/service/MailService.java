package com.chefsystem.service;

public interface MailService {
  void send(String to, String subject, String textBody);
}

