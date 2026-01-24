package com.chefsystem.security;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.repository.ChefAccountRepository;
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
public class ChefAccountStatusFilter extends OncePerRequestFilter {

    private final ChefAccountRepository chefAccountRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Only apply to chef routes, excluding login/logout/resources and the suspended
        // page itself
        if (path.startsWith("/chef/") && !isAllowedPath(path)) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();

            if (auth != null && auth.isAuthenticated() && hasChefRole(auth)) {
                String email = auth.getName();
                ChefAccount chef = chefAccountRepository.findByEmail(email).orElse(null);

                if (chef != null) {
                    ChefStatus status = chef.getAccountStatus();

                    if (status == ChefStatus.SUSPENDED || status == ChefStatus.BANNED || status == ChefStatus.BLOCKED) {
                        response.sendRedirect("/chef/suspended");
                        return;
                    }
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedPath(String path) {
        return path.equals("/chef/login") ||
                path.equals("/chef/logout") ||
                path.equals("/chef/suspended") ||
                path.startsWith("/chef/css/") ||
                path.startsWith("/chef/js/") ||
                path.startsWith("/chef/register") ||
                path.startsWith("/chef/verify-otp");
    }

    private boolean hasChefRole(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CHEF"));
    }
}
