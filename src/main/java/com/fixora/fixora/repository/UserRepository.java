package com.fixora.fixora.repository;

import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "department")
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "department")
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithDepartment(@Param("id") Long id);

    @EntityGraph(attributePaths = "department")
    List<User> findByRoleOrderByFullNameAsc(UserRole role);

    @EntityGraph(attributePaths = "department")
    List<User> findByRoleAndDepartmentIdOrderByFullNameAsc(UserRole role, Long departmentId);

    List<User> findByRoleAndActiveTrue(UserRole role);

    long countByRoleAndActiveTrue(UserRole role);
}
