package com.chefsystem.security;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

@Getter
public class ChefUserDetails implements UserDetails {

    private final ChefAccount chef;

    public ChefUserDetails(ChefAccount chef) {
        this.chef = chef;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_CHEF"));
    }

    @Override
    public String getPassword() {
        return chef.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return chef.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return chef.getAccountStatus() != ChefStatus.PENDING_OTP;
    }
}
