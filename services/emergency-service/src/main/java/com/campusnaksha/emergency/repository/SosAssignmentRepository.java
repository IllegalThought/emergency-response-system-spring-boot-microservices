package com.campusnaksha.emergency.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosAssignment;

import jakarta.persistence.LockModeType;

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


List<SosAssignment> findByGuardIdAndStatusOrderByOfferedAtDesc(
        UUID guardId,
        AssignmentStatus status
);

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT a FROM SosAssignment a
        WHERE a.id = :assignmentId
        """)
Optional<SosAssignment> findByIdForUpdate(
        @Param("assignmentId") UUID assignmentId
);


boolean existsBySosRequestIdAndGuardIdAndStatusIn(
        UUID sosId,
        UUID guardId,
        java.util.Collection<AssignmentStatus> statuses
);


}