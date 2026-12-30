package com.ayushi.smartdms.service;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.MapJoin;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dynamic JPA Specifications for multi-criteria, tag, metadata, and full-text document search.
 */
public final class DocumentSpecification {

    private DocumentSpecification() {
    }

    public static Specification<Document> withFilters(
            String keyword,
            String category,
            DocumentStatus status,
            String tag,
            String metadataKey,
            String metadataValue,
            String fileType,
            Long uploadedById,
            LocalDate startDate,
            LocalDate endDate) {

        return (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }

            List<Predicate> predicates = new ArrayList<>();

            if (hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descMatch = cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern);
                Predicate ocrMatch = cb.like(cb.lower(cb.coalesce(root.get("extractedText").as(String.class), "")), pattern);
                predicates.add(cb.or(titleMatch, descMatch, ocrMatch));
            }

            if (hasText(category)) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (hasText(fileType)) {
                String typePattern = "%" + fileType.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(cb.coalesce(root.get("fileType"), "")), typePattern));
            }

            if (uploadedById != null) {
                predicates.add(cb.equal(root.get("uploadedBy").get("id"), uploadedById));
            }

            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("uploadedAt"), startDate.atStartOfDay()));
            }

            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("uploadedAt"), endDate.atTime(LocalTime.MAX)));
            }

            if (hasText(tag)) {
                Join<Document, String> tagJoin = root.join("tags", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(tagJoin), tag.trim().toLowerCase(Locale.ROOT)));
            }

            if (hasText(metadataKey) || hasText(metadataValue)) {
                MapJoin<Document, String, String> metaJoin = root.joinMap("metadata", JoinType.INNER);
                if (hasText(metadataKey)) {
                    predicates.add(cb.equal(cb.lower(metaJoin.key()), metadataKey.trim().toLowerCase(Locale.ROOT)));
                }
                if (hasText(metadataValue)) {
                    String valPattern = "%" + metadataValue.trim().toLowerCase(Locale.ROOT) + "%";
                    predicates.add(cb.like(cb.lower(metaJoin.value()), valPattern));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
