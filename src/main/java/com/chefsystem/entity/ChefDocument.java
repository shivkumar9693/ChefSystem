package com.chefsystem.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "chef_verification_docs")
@Data
public class ChefDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "chef_id", nullable = false)
    private ChefAccount chef;

    private String documentType; // PASSPORT, DRIVER_LICENSE
    private String documentUrl;

    private String verificationStatus = "PENDING";
    private String adminNotes;

    private LocalDateTime uploadTimestamp = LocalDateTime.now();
}
