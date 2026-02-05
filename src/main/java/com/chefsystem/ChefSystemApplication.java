package com.chefsystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class ChefSystemApplication {
  public static void main(String[] args) {
    // Launch Application
    SpringApplication.run(ChefSystemApplication.class, args);
  }
}
