package com.fixora.fixora.repository;

import com.fixora.fixora.entity.Feedback;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    @EntityGraph(attributePaths = {"citizen"})
    Optional<Feedback> findByComplaintId(Long complaintId);

    boolean existsByComplaintId(Long complaintId);

    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double findAverageRating();
}
