package com.chefsystem.dto;

import com.chefsystem.entity.AdminRole;
import java.util.Set;

public record AdminProfileDto(
    Long id,
    String email,
    boolean twoFactorEnabled,
    Set<AdminRole> roles
) {}

