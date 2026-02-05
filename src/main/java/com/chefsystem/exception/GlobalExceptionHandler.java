package com.chefsystem.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  public Object handleConflict(org.springframework.dao.DataIntegrityViolationException ex, HttpServletRequest req) {
    String message = "A data conflict occurred. Please try again.";

    // Check if it's likely a registration conflict
    String exMsg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
    if (exMsg.contains("users") || exMsg.contains("email") || exMsg.contains("phone")
        || req.getRequestURI().contains("register")) {
      message = "This email or phone number is already registered. Please use a different one or login.";
    }

    String path = req.getRequestURI();

    if (path.startsWith("/api/")) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
          "timestamp", Instant.now().toString(),
          "status", 409,
          "error", "Conflict",
          "message", message,
          "path", path));
    }

    ModelAndView mav = new ModelAndView("error");
    mav.addObject("status", 409);
    mav.addObject("message", message);
    mav.addObject("path", path);
    return mav;
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex, HttpServletRequest req) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
        "timestamp", Instant.now().toString(),
        "status", 400,
        "error", "Bad Request",
        "message", ex.getMessage(),
        "path", req.getRequestURI()));
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public Object handleResourceNotFound(NoResourceFoundException ex, HttpServletRequest req) {
    if (req.getRequestURI().startsWith("/api/")) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "timestamp", Instant.now().toString(),
          "status", 404,
          "error", "Not Found",
          "message", ex.getMessage(),
          "path", req.getRequestURI()));
    }
    ModelAndView mav = new ModelAndView("error");
    mav.addObject("status", 404);
    mav.addObject("message", "The page you are looking for does not exist.");
    mav.addObject("path", req.getRequestURI());
    return mav;
  }

  @ExceptionHandler(NotFoundException.class)
  public Object handleNotFound(NotFoundException ex, HttpServletRequest req) {
    if (req.getRequestURI().startsWith("/api/")) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "timestamp", Instant.now().toString(),
          "status", 404,
          "error", "Not Found",
          "message", ex.getMessage(),
          "path", req.getRequestURI()));
    }
    ModelAndView mav = new ModelAndView("error");
    mav.addObject("status", 404);
    mav.addObject("message", ex.getMessage());
    mav.addObject("path", req.getRequestURI());
    return mav;
  }

  @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
  public ResponseEntity<Map<String, Object>> handleAccessDenied(Exception ex, HttpServletRequest req) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
        "timestamp", Instant.now().toString(),
        "status", 403,
        "error", "Forbidden",
        "message", "Access Denied",
        "path", req.getRequestURI()));
  }

  @ExceptionHandler(Exception.class)
  public Object handleGeneric(Exception ex, HttpServletRequest req) {
    String path = req.getRequestURI();

    // For API requests, return JSON
    if (path.startsWith("/api/")) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
          "timestamp", Instant.now().toString(),
          "status", 500,
          "error", "Internal Server Error",
          "message", ex.getMessage() != null ? ex.getMessage() : "Unexpected error",
          "exception", ex.getClass().getName(),
          "path", path));
    }

    // For browser requests, show the pretty error page
    org.springframework.web.servlet.ModelAndView mav = new org.springframework.web.servlet.ModelAndView("error");
    mav.addObject("status", 500);
    mav.addObject("message", ex.getMessage() != null ? ex.getMessage() : "An unexpected culinary error occurred.");
    mav.addObject("path", path);
    return mav;
  }
}
