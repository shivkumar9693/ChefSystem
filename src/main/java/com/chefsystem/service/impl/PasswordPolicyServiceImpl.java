package com.chefsystem.service.impl;

import com.chefsystem.exception.BadRequestException;
import com.chefsystem.service.PasswordPolicyService;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class PasswordPolicyServiceImpl implements PasswordPolicyService {

  private static final int MIN_LEN = 10;
  private static final Pattern UPPER = Pattern.compile(".*[A-Z].*");
  private static final Pattern LOWER = Pattern.compile(".*[a-z].*");
  private static final Pattern DIGIT = Pattern.compile(".*[0-9].*");
  private static final Pattern SPECIAL = Pattern.compile(".*[^A-Za-z0-9].*");

  @Override
  public void validateOrThrow(String rawPassword) {
    // FR-ADM-AUTH-17: strong password rules
    if (rawPassword == null || rawPassword.isBlank()) {
      throw new BadRequestException("Password is required.");
    }
    if (rawPassword.length() < MIN_LEN) {
      throw new BadRequestException("Password must be at least " + MIN_LEN + " characters.");
    }
    if (!UPPER.matcher(rawPassword).matches()) {
      throw new BadRequestException("Password must include at least 1 uppercase letter.");
    }
    if (!LOWER.matcher(rawPassword).matches()) {
      throw new BadRequestException("Password must include at least 1 lowercase letter.");
    }
    if (!DIGIT.matcher(rawPassword).matches()) {
      throw new BadRequestException("Password must include at least 1 digit.");
    }
    if (!SPECIAL.matcher(rawPassword).matches()) {
      throw new BadRequestException("Password must include at least 1 special character.");
    }
  }
}

