package com.chefsystem.service;

import com.chefsystem.dto.ChefProfileViewDTO;

public interface ChefProfileViewService {
    ChefProfileViewDTO getChefProfile(Long chefId);
}
