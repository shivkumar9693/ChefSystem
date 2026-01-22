package com.chefsystem.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminLoginForm {
  @NotBlank
  @Email
  private String email;

  @NotBlank
  private String password;

  // FR-ADM-AUTH-20: CAPTCHA after repeated failures (only required when server asks for it)
  private String captchaAnswer;
}

