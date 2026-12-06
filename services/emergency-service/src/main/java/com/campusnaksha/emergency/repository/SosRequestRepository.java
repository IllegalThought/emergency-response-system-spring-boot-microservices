package com.campusnaksha.emergency.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;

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
}