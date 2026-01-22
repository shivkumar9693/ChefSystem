package com.chefsystem.security;

import com.chefsystem.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserDetailsService implements UserDetailsService {

  private final AdminUserRepository adminUserRepository;

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return adminUserRepository.findByEmailIgnoreCase(username)
        .map(AdminUserDetails::new)
        .orElseThrow(() -> new UsernameNotFoundException("Admin not found"));
  }
}

