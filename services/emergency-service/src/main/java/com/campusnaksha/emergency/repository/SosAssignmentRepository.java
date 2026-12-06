package com.campusnaksha.emergency.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosAssignment;

public interface SosAssignmentRepository
        extends JpaRepository<SosAssignment, UUID> {

    List<SosAssignment> findBySosRequestIdOrderByOfferedAtDesc(
            UUID sosId
    );

    List<SosAssignment> findByGuardIdOrderByOfferedAtDesc(
            UUID guardId
    );

    Optional<SosAssignment> findFirstBySosRequestIdAndStatusOrderByOfferedAtDesc(
            UUID sosId,
            AssignmentStatus status
    );

    Optional<SosAssignment> findFirstByGuardIdAndStatusOrderByOfferedAtDesc(
            UUID guardId,
            AssignmentStatus status
    );
}