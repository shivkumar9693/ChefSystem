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

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

  private final AppProperties props;
  private final CaptchaValidationFilter captchaValidationFilter;
  private final TwoFactorEnforcementFilter twoFactorEnforcementFilter;
  private final AdminAuthSuccessHandler adminAuthSuccessHandler;
  private final AdminAuthFailureHandler adminAuthFailureHandler;
  private final AdminLogoutSuccessHandler adminLogoutSuccessHandler;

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
    // Needed so Spring Security SessionRegistry receives session destroyed events.
    return new HttpSessionEventPublisher();
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(Customizer.withDefaults())
        .sessionManagement(sm -> sm
            .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            // FR-ADM-AUTH-14: concurrent session control
            .maximumSessions(props.getSecurity().getSession().getMaxConcurrentSessions())
            .maxSessionsPreventsLogin(!props.getSecurity().getSession().isExpireOldSessionOnNewLogin())
            .sessionRegistry(sessionRegistry()))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/assets/**", "/css/**", "/js/**", "/images/**", "/webfonts/**").permitAll()
            .requestMatchers("/admin/login", "/admin/forgot-password", "/admin/reset-password", "/admin/2fa")
            .permitAll()
            .requestMatchers("/admin/super/**").hasRole("SUPER_ADMIN") // FR-ADM-AUTH-11
            .requestMatchers("/admin/api/**").hasAnyRole("ADMIN", "SUPER_ADMIN") // FR-ADM-AUTH-15
            .requestMatchers("/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN") // FR-ADM-AUTH-11
            .anyRequest().denyAll())
        .addFilterBefore(captchaValidationFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(twoFactorEnforcementFilter, UsernamePasswordAuthenticationFilter.class)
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
