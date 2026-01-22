package com.chefsystem.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
  private Security security = new Security();
  private Otp otp = new Otp();
  private Seed seed = new Seed();

  @Data
  public static class Security {
    private Login login = new Login();
    private Session session = new Session();

    @Data
    public static class Login {
      private int maxFailedAttempts = 5;
      private int captchaThreshold = 3;
      private int lockMinutes = 15;
    }

    @Data
    public static class Session {
      private int timeoutWarningSeconds = 60;
      private int maxConcurrentSessions = 1;
      private boolean expireOldSessionOnNewLogin = true;
    }
  }

  @Data
  public static class Otp {
    private Purpose reset = new Purpose();
    private Purpose twoFactor = new Purpose();

    @Data
    public static class Purpose {
      private int ttlMinutes = 10;
    }
  }

  @Data
  public static class Seed {
    private String superAdminEmail;
    private String superAdminPassword;
  }
}

