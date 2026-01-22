package com.chefsystem.util;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestUtil {
  private RequestUtil() {}

  public static String clientIp(HttpServletRequest request) {
    // If behind a proxy/load balancer, configure ForwardedHeaderFilter; this is still safe as an audit hint.
    String xf = request.getHeader("X-Forwarded-For");
    if (xf != null && !xf.isBlank()) {
      String first = xf.split(",")[0].trim();
      if (!first.isBlank()) return first;
    }
    return request.getRemoteAddr();
  }

  public static String userAgent(HttpServletRequest request) {
    String ua = request.getHeader("User-Agent");
    return ua == null ? null : ua;
  }
}

