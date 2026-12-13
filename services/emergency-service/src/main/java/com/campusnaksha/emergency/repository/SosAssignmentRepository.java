
package com.campusnaksha.emergency.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campusnaksha.emergency.dto.AssignmentLink;
import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosAssignment;

import jakarta.persistence.LockModeType;

public interface SosAssignmentRepository
        extends JpaRepository<SosAssignment, UUID> {

    // =====================================================
    // 1. GET ASSIGNMENT HISTORY BY SOS
    // =====================================================

    List<SosAssignment> findBySosRequestIdOrderByOfferedAtDesc(
            UUID sosId
    );

    // =====================================================
    // 2. GET ASSIGNMENT HISTORY BY GUARD
    // =====================================================

    List<SosAssignment> findByGuardIdOrderByOfferedAtDesc(
            UUID guardId
    );

    // =====================================================
    // 3. FIND LATEST ASSIGNMENT BY SOS AND STATUS
    // =====================================================

    Optional<SosAssignment>
    findFirstBySosRequestIdAndStatusOrderByOfferedAtDesc(
            UUID sosId,
            AssignmentStatus status
    );

    // =====================================================
    // 4. FIND LATEST ASSIGNMENT BY GUARD AND STATUS
    // =====================================================

    Optional<SosAssignment>
    findFirstByGuardIdAndStatusOrderByOfferedAtDesc(
            UUID guardId,
            AssignmentStatus status
    );

    // =====================================================
    // 5. FIND ALL ASSIGNMENTS BY GUARD AND STATUS
    // =====================================================

    List<SosAssignment>
    findByGuardIdAndStatusOrderByOfferedAtDesc(
            UUID guardId,
            AssignmentStatus status
    );

    // =====================================================
    // 6. LOCK ASSIGNMENT FOR UPDATE
    // =====================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a
            FROM SosAssignment a
            WHERE a.id = :assignmentId
            """)
    Optional<SosAssignment> findByIdForUpdate(
            @Param("assignmentId") UUID assignmentId
    );

    // =====================================================
    // 7. CHECK PREVIOUSLY REJECTED OR EXPIRED GUARDS
    // =====================================================

    boolean existsBySosRequestIdAndGuardIdAndStatusIn(
            UUID sosId,
            UUID guardId,
            Collection<AssignmentStatus> statuses
    );

    // =====================================================
    // 8. FETCH ASSIGNMENT RELATIONSHIP IDS
    // Used by accept, reject, and expiration services.
    // =====================================================

    @Query("""
            SELECT new com.campusnaksha.emergency.dto.AssignmentLink(
                a.sosRequest.id,
                a.guard.id
            )
            FROM SosAssignment a
            WHERE a.id = :assignmentId
            """)
    Optional<AssignmentLink> findLinkIds(
            @Param("assignmentId") UUID assignmentId
    );

    // =====================================================
    // 9. FIND EXPIRED PENDING SOS OFFERS
    // Used by SosOfferExpiryScheduler.
    // =====================================================

    List<SosAssignment>
    findTop50ByStatusAndOfferedAtLessThanEqualOrderByOfferedAtAsc(
            AssignmentStatus status,
            Instant cutoff
    );

}
