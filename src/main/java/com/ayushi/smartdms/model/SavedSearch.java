package com.ayushi.smartdms.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavedSearch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String keyword;

    private String category;

    @Enumerated(EnumType.STRING)
    private DocumentStatus status;

    private String tag;

    private String metadataKey;

    private String metadataValue;

    private String fileType;

    private Long uploadedById;

    private LocalDate startDate;

    private LocalDate endDate;

    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
