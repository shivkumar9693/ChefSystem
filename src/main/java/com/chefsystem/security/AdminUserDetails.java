package com.chefsystem.security;

import com.chefsystem.entity.AdminRole;
import com.chefsystem.entity.AdminUser;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class AdminUserDetails implements UserDetails {

  private final AdminUser adminUser;

  public AdminUserDetails(AdminUser adminUser) {
    this.adminUser = adminUser;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    Set<AdminRole> roles = adminUser.getRoles();
    return roles.stream()
        .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
        .collect(Collectors.toSet());
  }

  @Override
  public String getPassword() {
    return adminUser.getPasswordHash();
  }

  @Override
  public String getUsername() {
    return adminUser.getEmail();
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return !adminUser.isLockedNow();
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return adminUser.isEnabled();
  }
}

