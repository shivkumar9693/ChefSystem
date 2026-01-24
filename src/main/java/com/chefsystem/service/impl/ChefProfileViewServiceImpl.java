package com.chefsystem.service.impl;

import com.chefsystem.dto.ChefProfileViewDTO;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.entity.GalleryImage;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.ChefReviewRepository;
import com.chefsystem.repository.GalleryImageRepository;
import com.chefsystem.service.ChefProfileViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChefProfileViewServiceImpl implements ChefProfileViewService {

    private final ChefAccountRepository chefAccountRepository;
    private final GalleryImageRepository galleryImageRepository;
    private final ChefReviewRepository chefReviewRepository;

    @Override
    public ChefProfileViewDTO getChefProfile(Long chefId) {
        ChefAccount chef = chefAccountRepository.findById(chefId)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        // FR-24: Hide inactive chefs
        if (chef.getAccountStatus() == ChefStatus.SUSPENDED || chef.getAccountStatus() == ChefStatus.BANNED) {
            throw new RuntimeException("Chef profile is not available");
        }

        // Fetch Gallery (FR-16, FR-18, FR-20: Approved only)
        List<GalleryImage> gallery = galleryImageRepository.findByChefIdAndStatusOrderByDisplayCmdAsc(
                chefId, GalleryImage.VerificationStatus.APPROVED);

        // Fetch Ratings (FR-12, FR-13)
        Double avgRating = chefReviewRepository.getAverageRating(chefId);
        long totalReviews = chefReviewRepository.countByChefId(chefId);

        // Map to DTO
        ChefProfileViewDTO dto = new ChefProfileViewDTO();
        dto.setId(chef.getId());
        dto.setFullName(chef.getFullName());
        // FR-02: Default avatar in UI if null
        dto.setProfilePhotoUrl(chef.getProfilePhotoUrl());
        dto.setBio(chef.getBio());
        dto.setExperienceYears(chef.getExperienceYears());
        dto.setSpecialties(chef.getSpecialties());
        dto.setHourlyRate(chef.getHourlyRate());
        dto.setAvailabilityStatus(chef.getAvailabilityStatus());
        dto.setServiceRadiusKm(chef.getServiceRadiusKm());
        dto.setCertifications(chef.getCertifications());

        dto.setAverageRating(avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 0.0);
        dto.setTotalReviews(totalReviews);
        dto.setGalleryImages(gallery);

        return dto;
    }
}
