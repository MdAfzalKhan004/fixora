package com.fixora.fixora.repository;

import com.fixora.fixora.entity.ComplaintAttachment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ComplaintAttachmentRepository extends JpaRepository<ComplaintAttachment, Long> {

    @EntityGraph(attributePaths = {"uploadedBy"})
    List<ComplaintAttachment> findByComplaintIdOrderByCreatedAtAsc(Long complaintId);

    @EntityGraph(attributePaths = {"complaint", "complaint.citizen", "complaint.assignedOfficer", "uploadedBy"})
    @Query("SELECT a FROM ComplaintAttachment a WHERE a.id = :id")
    Optional<ComplaintAttachment> findDetailedById(@Param("id") Long id);

    long countByComplaintId(Long complaintId);
}
