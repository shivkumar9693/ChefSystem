package com.chefsystem.admin.service;

import com.chefsystem.admin.entity.*;
import com.chefsystem.admin.repository.*;
import com.chefsystem.security.AdminUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ContentService {

    @Autowired
    private CuisineRepository cuisineRepository;

    @Autowired
    private ContentPageRepository contentPageRepository;

    @Autowired
    private FAQRepository faqRepository;

    @Autowired
    private BannerRepository bannerRepository;

    @Autowired
    private ContentAuditLogRepository auditLogRepository;

    @Autowired
    private ContentVersionRepository versionRepository;

    // FR-9.1.1, FR-9.1.2 Cuisine Management
    public List<Cuisine> getAllCuisines() {
        return cuisineRepository.findAllByOrderByNameAsc();
    }

    public Cuisine getCuisineById(Long id) {
        return cuisineRepository.findById(id).orElseThrow(() -> new RuntimeException("Cuisine not found"));
    }

    public Cuisine saveCuisine(Cuisine cuisine) {
        Cuisine saved = cuisineRepository.save(cuisine);
        logAudit("CUISINE", saved.getId(), cuisine.getId() == null ? "CREATE" : "UPDATE",
                "Cuisine: " + cuisine.getName());
        return saved;
    }

    public void deleteCuisine(Long id) {
        cuisineRepository.deleteById(id);
        logAudit("CUISINE", id, "DELETE", "Cuisine deleted");
    }

    // FR-9.1.3-9.1.5 Content Pages (Terms, Policies, etc.)
    public List<ContentPage> getAllContentPages() {
        return contentPageRepository.findAll();
    }

    public ContentPage getContentPageByKey(String pageKey) {
        // Try exact match
        return contentPageRepository.findByPageKey(pageKey)
                // Try Uppercase
                .or(() -> contentPageRepository.findByPageKey(pageKey.toUpperCase()))
                // Try Lowercase
                .or(() -> contentPageRepository.findByPageKey(pageKey.toLowerCase()))
                // Fallback to new
                .orElseGet(() -> {
                    ContentPage page = new ContentPage();
                    page.setPageKey(pageKey.toUpperCase()); // Default to UPPER for consistency
                    page.setTitle(pageKey.replace("_", " "));
                    page.setContent("");
                    return page;
                });
    }

    public ContentPage saveContentPage(ContentPage page) {
        // FR-9.1.8 Version Control
        if (page.getId() != null) {
            ContentPage existing = contentPageRepository.findById(page.getId()).orElse(null);
            if (existing != null) {
                saveVersion(existing);
                page.setVersion(existing.getVersion() + 1);
            }
        }

        ContentPage saved = contentPageRepository.save(page);
        logAudit("CONTENT_PAGE", saved.getId(), "UPDATE", "Page: " + page.getPageKey());
        return saved;
    }

    // FR-9.1.7 Publish/Unpublish
    public void publishContentPage(Long id) {
        ContentPage page = contentPageRepository.findById(id).orElseThrow();
        page.setPublished(true);
        page.setPublishedAt(LocalDateTime.now());
        contentPageRepository.save(page);
        logAudit("CONTENT_PAGE", id, "PUBLISH", "Published: " + page.getPageKey());
    }

    public void unpublishContentPage(Long id) {
        ContentPage page = contentPageRepository.findById(id).orElseThrow();
        page.setPublished(false);
        contentPageRepository.save(page);
        logAudit("CONTENT_PAGE", id, "UNPUBLISH", "Unpublished: " + page.getPageKey());
    }

    private void saveVersion(ContentPage page) {
        ContentVersion version = new ContentVersion();
        version.setPageKey(page.getPageKey());
        version.setVersion(page.getVersion());
        version.setTitle(page.getTitle());
        version.setContent(page.getContent());
        version.setCreatedBy(getCurrentUsername());
        versionRepository.save(version);
    }

    public List<ContentVersion> getVersionHistory(String pageKey) {
        return versionRepository.findByPageKeyOrderByVersionDesc(pageKey);
    }

    // FR-9.1.6 FAQ Management
    public List<FAQ> getAllFAQs() {
        return faqRepository.findAllByOrderByDisplayOrderAsc();
    }

    public FAQ getFAQById(Long id) {
        return faqRepository.findById(id).orElseThrow(() -> new RuntimeException("FAQ not found"));
    }

    public FAQ saveFAQ(FAQ faq) {
        FAQ saved = faqRepository.save(faq);
        logAudit("FAQ", saved.getId(), faq.getId() == null ? "CREATE" : "UPDATE", "Question: " + faq.getQuestion());
        return saved;
    }

    public void deleteFAQ(Long id) {
        faqRepository.deleteById(id);
        logAudit("FAQ", id, "DELETE", "FAQ deleted");
    }

    // FR-9.1.9, FR-9.1.10 Banner Management
    public List<Banner> getAllBanners() {
        return bannerRepository.findAll();
    }

    /**
     * Retrieves active banners filtered by current date/time in memory.
     * This avoids timezone mismatches between DB and App logic.
     */
    public List<Banner> getActiveBanners() {
        LocalDateTime now = LocalDateTime.now();
        return bannerRepository.findByActiveTrue().stream()
                .filter(b -> (b.getStartDate() == null || !b.getStartDate().isAfter(now)) &&
                        (b.getEndDate() == null || !b.getEndDate().isBefore(now)))
                .collect(java.util.stream.Collectors.toList());
    }

    public Banner getBannerById(Long id) {
        return bannerRepository.findById(id).orElseThrow(() -> new RuntimeException("Banner not found"));
    }

    public Banner saveBanner(Banner banner) {
        Banner saved = bannerRepository.save(banner);
        logAudit("BANNER", saved.getId(), banner.getId() == null ? "CREATE" : "UPDATE", "Banner: " + banner.getTitle());
        return saved;
    }

    public void deleteBanner(Long id) {
        bannerRepository.deleteById(id);
        logAudit("BANNER", id, "DELETE", "Banner deleted");
    }

    // FR-9.1.13 Audit Trail
    private void logAudit(String contentType, Long contentId, String action, String details) {
        ContentAuditLog log = new ContentAuditLog();
        log.setContentType(contentType);
        log.setContentId(contentId);
        log.setAction(action);
        log.setChangeDetails(details);
        log.setPerformedBy(getCurrentUsername());
        auditLogRepository.save(log);
    }

    private String getCurrentUsername() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof AdminUserDetails) {
                return ((AdminUserDetails) principal).getUsername();
            }
        } catch (Exception e) {
            // Ignore
        }
        return "System";
    }
}
