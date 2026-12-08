package com.campusnaksha.emergency.repository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;

import jakarta.persistence.LockModeType;

public interface GuardRepository extends JpaRepository<Guard, UUID> {

    Optional<Guard> findByUserId(UUID userId);

    Optional<Guard> findByEmployeeNumber(String employeeNumber);

    List<Guard> findAllByStatus(GuardStatus status);

    boolean existsByUserId(UUID userId);

    boolean existsByEmployeeNumber(String employeeNumber);

@Modifying
@Query(value = """
        UPDATE guards
        SET status = 'RESERVED',
            version = version + 1,
            updated_at = :now
        WHERE id = :guardId
          AND status = 'AVAILABLE'
          AND last_latitude IS NOT NULL
          AND last_longitude IS NOT NULL
          AND last_location_update >= :cutoff
          AND last_location_update <= :now
        """, nativeQuery = true)
int reserveIfAvailable(
        @Param("guardId") UUID guardId,
        @Param("cutoff") Instant cutoff,
        @Param("now") Instant now
);

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT g FROM Guard g
        WHERE g.id = :guardId
        """)
Optional<Guard> findByIdForUpdate(
        @Param("guardId") UUID guardId
);



}