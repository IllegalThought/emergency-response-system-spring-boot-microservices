package com.campusnaksha.emergency.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;

import jakarta.persistence.LockModeType;

public interface SosRequestRepository extends JpaRepository<SosRequest, UUID> {

    List<SosRequest> findByStudentUserIdOrderByCreatedAtDesc(
            UUID studentUserId
    );

    List<SosRequest> findByStatusOrderByCreatedAtDesc(
            SosStatus status
    );

    List<SosRequest> findByAssignedGuardIdOrderByCreatedAtDesc(
            UUID guardId
    );


@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT s FROM SosRequest s
        WHERE s.id = :sosId
        """)
Optional<SosRequest> findByIdForUpdate(
        @Param("sosId") UUID sosId
);
// Find SOS requests waiting for a new guard.
// Returns only their UUIDs to avoid loading unnecessary entities.
@Query("""
        SELECT s.id
        FROM SosRequest s
        WHERE s.status = :status
          AND s.assignedGuard IS NULL
        ORDER BY s.updatedAt ASC
        """)
List<UUID> findUnassignedIdsByStatus(
        @Param("status") SosStatus status
);


}