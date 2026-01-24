package com.chefsystem.service;

import com.chefsystem.dto.search.ChefFilterDTO;
import com.chefsystem.dto.search.ChefSearchResultDTO;
import java.util.List;

public interface ChefSearchService {
    List<ChefSearchResultDTO> searchChefs(ChefFilterDTO filterDTO);
}
