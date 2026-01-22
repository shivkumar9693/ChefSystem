package com.chefsystem.service;

public interface PasswordPolicyService {
  void validateOrThrow(String rawPassword);
}

