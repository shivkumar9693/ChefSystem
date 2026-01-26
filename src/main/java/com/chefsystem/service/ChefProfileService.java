package com.chefsystem.service;

import com.chefsystem.entity.ChefAccount;
import com.chefsystem.entity.ChefStatus;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChefProfileService {

    private final ChefAccountRepository chefRepository;
    private final FileStorageService fileStorageService;
    private final com.chefsystem.admin.repository.UserRepository adminUserRepository;
    private final com.chefsystem.admin.repository.ChefRepository adminChefRepository;

    @Transactional
    public void updateProfile(String email, ChefAccount formData, MultipartFile profilePhoto,
            java.util.List<MultipartFile> galleryImages,
            MultipartFile governmentId, MultipartFile hygieneCertificate) {
        ChefAccount chefAccount = chefRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Chef not found"));

        // Update Text Fields
        chefAccount.setBio(formData.getBio());
        chefAccount.setExperienceYears(formData.getExperienceYears());
        chefAccount.setSpecialties(formData.getSpecialties());
        chefAccount.setServiceRadiusKm(formData.getServiceRadiusKm());
        chefAccount.setCity(formData.getCity());
        chefAccount.setCountry(formData.getCountry());
        chefAccount.setPreferredLanguage(formData.getPreferredLanguage());

        // New Fields
        chefAccount.setHourlyRate(formData.getHourlyRate());
        chefAccount.setLatitude(formData.getLatitude());
        chefAccount.setLongitude(formData.getLongitude());
        chefAccount.setCertifications(formData.getCertifications());

        // Handle Profile Photo
        if (profilePhoto != null && !profilePhoto.isEmpty()) {
            String url = fileStorageService.store(profilePhoto);
            chefAccount.setProfilePhotoUrl(url);
        }

        // Handle Verification Documents
        if (governmentId != null && !governmentId.isEmpty()) {
            String url = fileStorageService.store(governmentId);
            chefAccount.setGovernmentIdUrl(url);
        }
        if (hygieneCertificate != null && !hygieneCertificate.isEmpty()) {
            String url = fileStorageService.store(hygieneCertificate);
            chefAccount.setHygieneCertificateUrl(url);
        }

        // Handle Gallery Images (Append to existing)
        if (galleryImages != null && !galleryImages.isEmpty()) {
            StringBuilder currentGallery = new StringBuilder(
                    chefAccount.getGalleryImagesUrls() != null ? chefAccount.getGalleryImagesUrls() : "");

            for (MultipartFile img : galleryImages) {
                if (!img.isEmpty()) {
                    String url = fileStorageService.store(img);
                    if (currentGallery.length() > 0)
                        currentGallery.append(",");
                    currentGallery.append(url);
                }
            }
            chefAccount.setGalleryImagesUrls(currentGallery.toString());
        }

        // Update Status logic
        if (chefAccount.getAccountStatus() == ChefStatus.VERIFIED
                || chefAccount.getAccountStatus() == ChefStatus.PENDING_OTP) {
            chefAccount.setAccountStatus(ChefStatus.PROFILE_COMPLETED);
        }

        chefRepository.save(chefAccount);
        syncToAdmin(chefAccount);
    }

    private void syncToAdmin(ChefAccount chefAccount) {
        // 1. Ensure User exists in Admin context
        com.chefsystem.admin.entity.User adminUser = adminUserRepository.findByEmail(chefAccount.getEmail())
                .orElseGet(() -> {
                    com.chefsystem.admin.entity.User u = new com.chefsystem.admin.entity.User();
                    u.setEmail(chefAccount.getEmail());
                    u.setPassword(chefAccount.getPasswordHash());
                    u.setFullName(chefAccount.getFullName());
                    u.setRole(com.chefsystem.admin.entity.User.Role.CHEF);
                    u.setEnabled(false); // Admin must approve
                    return adminUserRepository.save(u);
                });

        // 2. Ensure Chef record exists in Admin context
        com.chefsystem.admin.entity.Chef adminChef = adminChefRepository.findByUserId(adminUser.getId());
        if (adminChef == null) {
            adminChef = new com.chefsystem.admin.entity.Chef();
            adminChef.setUser(adminUser);
            adminChef.setStatus(com.chefsystem.admin.entity.ChefStatus.PENDING);
        }

        // 3. Sync details
        adminChef.setSpecialty(chefAccount.getSpecialties());
        adminChef.setLocation(chefAccount.getCity() + ", " + chefAccount.getCountry());
        adminChef.setExperienceYears(chefAccount.getExperienceYears());
        adminChef.setBio(chefAccount.getBio());
        adminChef.setLatitude(chefAccount.getLatitude());
        adminChef.setLongitude(chefAccount.getLongitude());

        // 4. Sync Documents
        adminChef.getDocumentUrls().clear();
        if (chefAccount.getGovernmentIdUrl() != null)
            adminChef.getDocumentUrls().add(chefAccount.getGovernmentIdUrl());
        if (chefAccount.getHygieneCertificateUrl() != null)
            adminChef.getDocumentUrls().add(chefAccount.getHygieneCertificateUrl());

        adminChefRepository.save(adminChef);
    }

    @Transactional
    public void deleteGalleryImage(String email, String imageUrl) {
        ChefAccount chef = chefRepository.findByEmail(email).orElseThrow();
        String current = chef.getGalleryImagesUrls();
        if (current != null && current.contains(imageUrl)) {
            // Remove from string
            java.util.List<String> urls = new java.util.ArrayList<>(java.util.Arrays.asList(current.split(",")));
            urls.remove(imageUrl);
            chef.setGalleryImagesUrls(String.join(",", urls));

            // Delete file physically
            fileStorageService.delete(imageUrl);

            chefRepository.save(chef);
        }
    }
}
