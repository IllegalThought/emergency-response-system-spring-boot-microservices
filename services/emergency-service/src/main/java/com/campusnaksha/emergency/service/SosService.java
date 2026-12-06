
package com.campusnaksha.emergency.service;

import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.emergency.dto.CreateSosRequest;
import com.campusnaksha.emergency.dto.SosResponse;
import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.repository.SosRequestRepository;

@Service
public class SosService {

    private final SosRequestRepository sosRepository;

    public SosService(SosRequestRepository sosRepository) {
        this.sosRepository = sosRepository;
    }

    // =========================================
    // CREATE STUDENT SOS
    // =========================================

    @Transactional
    public SosResponse createSos(
            UUID studentUserId,
            CreateSosRequest request
    ) {

        SosRequest sos = new SosRequest();

        // Never trust student IDs from request bodies.
        // The controller supplies this from the JWT.
        sos.setStudentUserId(studentUserId);

        sos.setMessage(request.message().trim());

        sos.setLatitude(
                request.latitude().setScale(
                        6, RoundingMode.HALF_UP
                )
        );

        sos.setLongitude(
                request.longitude().setScale(
                        6, RoundingMode.HALF_UP
                )
        );

        // No guard is assigned at creation time.
        sos.setStatus(SosStatus.CREATED);

        SosRequest saved =
                sosRepository.saveAndFlush(sos);

        return toResponse(saved);
    }

    // =========================================
    // STUDENT'S OWN SOS HISTORY
    // =========================================

    @Transactional(readOnly = true)
    public List<SosResponse> getMySosRequests(
            UUID studentUserId
    ) {

        return sosRepository
                .findByStudentUserIdOrderByCreatedAtDesc(
                        studentUserId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================
    // ENTITY TO DTO
    // =========================================

    private SosResponse toResponse(SosRequest sos) {

        return new SosResponse(
                sos.getId(),
                sos.getStudentUserId(),
                sos.getMessage(),
                sos.getLatitude(),
                sos.getLongitude(),
                sos.getStatus(),
                sos.getCreatedAt(),
                sos.getUpdatedAt()
        );
    }
}
