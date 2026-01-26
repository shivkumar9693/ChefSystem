package com.chefsystem.security;

import com.chefsystem.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final AppProperties props;
    private final CaptchaValidationFilter captchaValidationFilter;
    private final TwoFactorEnforcementFilter twoFactorEnforcementFilter;
    private final AdminAuthSuccessHandler adminAuthSuccessHandler;
    private final AdminAuthFailureHandler adminAuthFailureHandler;
    private final AdminLogoutSuccessHandler adminLogoutSuccessHandler;
    private final MaintenanceFilter maintenanceFilter;
    private final ChefUserDetailsService chefUserDetailsService;
    private final AdminUserDetailsService adminUserDetailsService;
    private final ChefAuthSuccessHandler chefAuthSuccessHandler;
    private final ChefAuthFailureHandler chefAuthFailureHandler;
    private final ChefAccountStatusFilter chefAccountStatusFilter;
    private final CustomerUserDetailsService customerUserDetailsService;
    private final CustomerAuthFailureHandler customerAuthFailureHandler;
    private final CustomerAccountStatusFilter customerAccountStatusFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    @org.springframework.core.annotation.Order(0)
    public SecurityFilterChain customerFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/auth/**", "/customer/**", "/api/customer/**", "/api/payments/**",
                        "/password-reset/**")
                .csrf(Customizer.withDefaults())
                .userDetailsService(customerUserDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**", "/css/**", "/js/**", "/webjars/**", "/password-reset/**",
                                "/customer/support/faq")
                        .permitAll()
                        .requestMatchers("/customer/**", "/api/customer/**", "/api/payments/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .formLogin(fl -> fl
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        .failureHandler(customerAuthFailureHandler)
                        .defaultSuccessUrl("/customer/dashboard", true)
                        .permitAll())
                .logout(lo -> lo
                        .logoutUrl("/auth/logout")
                        .logoutSuccessUrl("/auth/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"))
                .addFilterAfter(customerAccountStatusFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(1)
    public SecurityFilterChain chefFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/chef/**", "/api/chef/**")
                .csrf(Customizer.withDefaults())
                .userDetailsService(chefUserDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/chef/register", "/chef/register/**", "/chef/verify-otp", "/chef/login",
                                "/chef/forgot-password", "/chef/reset-password",
                                "/chef/suspended", "/chef/css/**",
                                "/chef/js/**", "/css/**", "/favicon.ico")
                        .permitAll()
                        .requestMatchers("/api/chef/**").hasRole("CHEF")
                        .anyRequest().hasRole("CHEF"))
                .addFilterBefore(chefAccountStatusFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(maintenanceFilter, UsernamePasswordAuthenticationFilter.class)
                .formLogin(fl -> fl
                        .loginPage("/chef/login")
                        .loginProcessingUrl("/chef/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(chefAuthSuccessHandler)
                        .failureHandler(chefAuthFailureHandler)
                        .defaultSuccessUrl("/chef/dashboard", true)
                        .permitAll())
                .logout(lo -> lo
                        .logoutUrl("/chef/logout")
                        .logoutSuccessUrl("/chef/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"));
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(2)
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/admin/**"))
                .userDetailsService(adminUserDetailsService) // Explicitly set AdminUserDetailsService
                .sessionManagement(sm -> sm
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        // FR-ADM-AUTH-14: concurrent session control
                        .maximumSessions(props.getSecurity().getSession().getMaxConcurrentSessions())
                        .maxSessionsPreventsLogin(!props.getSecurity().getSession().isExpireOldSessionOnNewLogin())
                        .sessionRegistry(sessionRegistry()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/legal/**", "/assets/**", "/css/**", "/js/**", "/images/**",
                                "/webfonts/**",
                                "/uploads/**",
                                "/webjars/**",
                                "/error",
                                "/favicon.ico")
                        .permitAll()
                        .requestMatchers("/admin/login", "/admin/forgot-password", "/admin/reset-password",
                                "/admin/2fa")
                        .permitAll()
                        .requestMatchers("/admin/super/**").hasRole("SUPER_ADMIN") // FR-ADM-AUTH-11
                        .requestMatchers("/admin/api/**").hasAnyRole("ADMIN", "SUPER_ADMIN") // FR-ADM-AUTH-15
                        .requestMatchers("/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN") // FR-ADM-AUTH-11
                        .anyRequest().permitAll())
                .addFilterBefore(captchaValidationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(twoFactorEnforcementFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(maintenanceFilter, TwoFactorEnforcementFilter.class)
                .formLogin(fl -> fl
                        .loginPage("/admin/login")
                        .loginProcessingUrl("/admin/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(adminAuthSuccessHandler)
                        .failureHandler(adminAuthFailureHandler)
                        .permitAll())
                .logout(lo -> lo
                        .logoutUrl("/admin/logout")
                        .logoutSuccessHandler(adminLogoutSuccessHandler)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"));

        return http.build();
    }
}
