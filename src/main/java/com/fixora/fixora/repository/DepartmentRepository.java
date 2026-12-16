package com.fixora.fixora.repository;

import com.fixora.fixora.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByDepartmentNameIgnoreCase(String departmentName);

    boolean existsByDepartmentNameIgnoreCase(String departmentName);

    List<Department> findByActiveTrueOrderByDepartmentNameAsc();

    List<Department> findAllByOrderByDepartmentNameAsc();

    long countByActiveTrue();
}
