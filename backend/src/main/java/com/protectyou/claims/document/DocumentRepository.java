package com.protectyou.claims.document;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    /** Newest first. */
    List<Document> findByClaimIdOrderByUploadedAtDescIdDesc(Long claimId);

    /** For the (simulated) virus-scan worker. */
    List<Document> findByStatusOrderByUploadedAtAsc(DocumentStatus status);
}
