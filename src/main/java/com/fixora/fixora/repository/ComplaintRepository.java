package com.fixora.fixora.repository;

import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {

    @Override
    @EntityGraph(attributePaths = {"category", "department", "assignedOfficer", "citizen", "aiSuggestedCategory"})
    Page<Complaint> findAll(Specification<Complaint> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "department", "assignedOfficer", "citizen", "aiSuggestedCategory"})
    @Query("SELECT c FROM Complaint c WHERE c.id = :id")
    Optional<Complaint> findDetailedById(@Param("id") Long id);

    Optional<Complaint> findTopByComplaintNumberStartingWithOrderByComplaintNumberDesc(String prefix);

    long countByStatus(ComplaintStatus status);

    long countByPriority(ComplaintPriority priority);

    long countByIsPublicTrue();

    long countByIsPublicTrueAndStatusIn(Collection<ComplaintStatus> statuses);

    long countByCitizenId(Long citizenId);

    long countByCitizenIdAndStatus(Long citizenId, ComplaintStatus status);

    long countByCitizenIdAndStatusIn(Long citizenId, Collection<ComplaintStatus> statuses);

    long countByAssignedOfficerId(Long officerId);

    long countByAssignedOfficerIdAndStatus(Long officerId, ComplaintStatus status);

    long countByAssignedOfficerIdAndStatusIn(Long officerId, Collection<ComplaintStatus> statuses);

    @Query("SELECT c.status, COUNT(c) FROM Complaint c GROUP BY c.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT c.priority, COUNT(c) FROM Complaint c GROUP BY c.priority")
    List<Object[]> countGroupedByPriority();

    @Query("SELECT c.category.categoryName, COUNT(c) FROM Complaint c GROUP BY c.category.categoryName ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupedByCategory();

    @Query("SELECT COALESCE(d.departmentName, 'Unassigned'), COUNT(c) FROM Complaint c LEFT JOIN c.department d GROUP BY d.departmentName ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupedByDepartment();
}
