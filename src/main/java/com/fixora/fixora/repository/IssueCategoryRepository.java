package com.fixora.fixora.repository;

import com.fixora.fixora.entity.IssueCategory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueCategoryRepository extends JpaRepository<IssueCategory, Long> {

    @EntityGraph(attributePaths = "defaultDepartment")
    Optional<IssueCategory> findByCategoryNameIgnoreCase(String categoryName);

    boolean existsByCategoryNameIgnoreCase(String categoryName);

    @EntityGraph(attributePaths = "defaultDepartment")
    List<IssueCategory> findByActiveTrueOrderByCategoryNameAsc();

    @EntityGraph(attributePaths = "defaultDepartment")
    List<IssueCategory> findAllByOrderByCategoryNameAsc();

    @EntityGraph(attributePaths = "defaultDepartment")
    Optional<IssueCategory> findWithDepartmentById(Long id);
}
