package com.chefsystem.security;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
@RequiredArgsConstructor
public class ChefUserDetailsService implements UserDetailsService {

    private final ChefAccountRepository chefRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        ChefAccount chef = chefRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Chef not found with email: " + email));

        // Assign CHEF role
        return new User(
                chef.getEmail(),
                chef.getPasswordHash(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_CHEF")));
    }
}
