package com.smartdms.osgi.search.model;

import java.time.LocalDate;

/**
 * Multi-criteria filter DTO matching Spring Boot UC 3 parameters.
 */
public class SearchCriteria {

    private String keyword;
    private String category;
    private DocumentStatus status;
    private String tag;
    private String metadataKey;
    private String metadataValue;
    private String fileType;
    private Long uploadedById;
    private LocalDate startDate;
    private LocalDate endDate;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public DocumentStatus getStatus() { return status; }
    public void setStatus(DocumentStatus status) { this.status = status; }

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public String getMetadataKey() { return metadataKey; }
    public void setMetadataKey(String metadataKey) { this.metadataKey = metadataKey; }

    public String getMetadataValue() { return metadataValue; }
    public void setMetadataValue(String metadataValue) { this.metadataValue = metadataValue; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public Long getUploadedById() { return uploadedById; }
    public void setUploadedById(Long uploadedById) { this.uploadedById = uploadedById; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
}
