package com.chefsystem.security;

import com.chefsystem.entity.Customer;
import com.chefsystem.entity.CustomerStatus;
import com.chefsystem.repository.CustomerRepository;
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

import java.util.List;

@Component
@RequiredArgsConstructor
public class CustomerAccountStatusFilter extends OncePerRequestFilter {

    private final CustomerRepository customerRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        // System.out.println("CustomerAccountStatusFilter: Checking path -> " + path);

        // Avoid infinite loop on suspended page
        if (!path.startsWith("/customer/suspended") && !path.startsWith("/css") && !path.startsWith("/js")
                && !path.startsWith("/favicon")) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();

            if (auth != null && auth.isAuthenticated() && hasCustomerRole(auth)) {
                String email = auth.getName().toLowerCase();

                // Use findAllByEmail to catch duplicate accounts where one might be suspended
                List<Customer> customers = customerRepository.findAllByEmail(email);

                if (customers.isEmpty()) {
                    // Warning: No customer record found for email: " + email
                }

                boolean isSuspended = false;
                for (Customer c : customers) {
                    if (c.getStatus() == CustomerStatus.SUSPENDED || c.getStatus() == CustomerStatus.BANNED) {
                        isSuspended = true;
                        break;
                    }
                }

                if (isSuspended) {
                    response.sendRedirect("/customer/suspended");
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean hasCustomerRole(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"));
    }
}
