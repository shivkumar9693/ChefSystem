package com.chefsystem.repository;

import com.chefsystem.entity.GalleryImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GalleryImageRepository extends JpaRepository<GalleryImage, Long> {
    List<GalleryImage> findByChefIdAndStatusOrderByDisplayCmdAsc(Long chefId, GalleryImage.VerificationStatus status);

    List<GalleryImage> findByChefId(Long chefId);
}
