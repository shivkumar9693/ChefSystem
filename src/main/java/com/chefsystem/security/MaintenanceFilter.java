package com.chefsystem.security;

import com.chefsystem.admin.entity.PlatformSettings;
import com.chefsystem.admin.service.PlatformSettingsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class MaintenanceFilter extends OncePerRequestFilter {

    private final PlatformSettingsService settingsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        PlatformSettings settings = settingsService.getSettings();

        // Check if maintenance mode is active
        if (Boolean.TRUE.equals(settings.getMaintenanceModeActive())) {
            String path = request.getRequestURI();

            // Allow static resources and login endpoints
            if (isAllowedPath(path)) {
                filterChain.doFilter(request, response);
                return;
            }

            // Allow Admins to access the system
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && isAdmin(auth)) {
                filterChain.doFilter(request, response);
                return;
            }

            // Block access for everyone else and show maintenance page
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType("text/html;charset=UTF-8");
            String message = settings.getMaintenanceMessage();
            if (message == null || message.trim().isEmpty()) {
                message = "System is currently under maintenance. Please check back later.";
            }

            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <title>Maintenance Mode</title>
                        <style>
                            body { font-family: 'Segoe UI', sans-serif; display: flex; align-items: center; justify-content: center; height: 100vh; background: #f3f4f6; margin: 0; }
                            .card { background: white; padding: 3rem; border-radius: 1rem; box-shadow: 0 10px 25px rgba(0,0,0,0.1); text-align: center; max-width: 500px; }
                            h1 { color: #4f46e5; margin-bottom: 1rem; }
                            p { color: #6b7280; line-height: 1.6; }
                        </style>
                    </head>
                    <body>
                        <div class="card">
                            <h1>🛠️ Under Maintenance</h1>
                            <p>%s</p>
                        </div>
                    </body>
                    </html>
                    """
                    .formatted(message);

            response.getWriter().write(html);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedPath(String path) {
        return path.equals("/favicon.ico") ||
                path.startsWith("/css/") ||
                path.startsWith("/js/") ||
                path.startsWith("/images/") ||
                path.startsWith("/assets/") ||
                path.startsWith("/webfonts/") ||
                path.equals("/admin/login") ||
                path.startsWith("/chef/login") ||
                path.startsWith("/chef/register") ||
                path.startsWith("/chef/verify-otp") ||
                path.startsWith("/api/auth/");
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"));
    }
}
