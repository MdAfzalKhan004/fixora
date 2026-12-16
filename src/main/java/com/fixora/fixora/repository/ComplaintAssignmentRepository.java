package com.fixora.fixora.repository;

import com.fixora.fixora.entity.ComplaintAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComplaintAssignmentRepository extends JpaRepository<ComplaintAssignment, Long> {

    @EntityGraph(attributePaths = {"department", "officer", "assignedBy"})
    List<ComplaintAssignment> findByComplaintIdOrderByAssignedAtDesc(Long complaintId);

    Optional<ComplaintAssignment> findByComplaintIdAndCurrentTrue(Long complaintId);
}
