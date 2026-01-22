package com.chefsystem.mapper;

import com.chefsystem.dto.AdminProfileDto;
import com.chefsystem.entity.AdminUser;
import org.springframework.stereotype.Component;

@Component
public class AdminUserMapper {
  public AdminProfileDto toProfile(AdminUser user) {
    return new AdminProfileDto(
        user.getId(),
        user.getEmail(),
        user.isTwoFactorEnabled(),
        user.getRoles()
    );
  }
}

