package com.chefsystem.controller;

import com.chefsystem.repository.AdminSessionRecordRepository;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/api/session")
public class AdminSessionApiController {

  private final AdminSessionRecordRepository adminSessionRecordRepository;

  /**
   * FR-ADM-AUTH-15: Secure API access (authenticated request).
   * Used by the UI to keep the session active (FR-ADM-AUTH-19).
   */
  @GetMapping("/ping")
  public ResponseEntity<Void> ping(Authentication authentication, HttpSession session) {
    String sessionId = session.getId();
    adminSessionRecordRepository.findBySessionId(sessionId).ifPresent(sr -> {
      sr.setLastSeenAt(Instant.now());
      adminSessionRecordRepository.save(sr);
    });
    return ResponseEntity.noContent().build();
  }
}

