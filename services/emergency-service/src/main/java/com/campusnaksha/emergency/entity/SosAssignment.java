package com.campusnaksha.emergency.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "sos_assignments")
public class SosAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "sos_id",
            nullable = false
    )
    private SosRequest sosRequest;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "guard_id",
            nullable = false
    )
    private Guard guard;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private AssignmentStatus status;

    @Column(
            name = "distance_meters",
            precision = 12,
            scale = 2
    )
    private BigDecimal distanceMeters;

    @Column(
            name = "offered_at",
            nullable = false
    )
    private Instant offeredAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @PrePersist
    void onCreate() {

        if (status == null) {
            status = AssignmentStatus.PENDING;
        }

        if (offeredAt == null) {
            offeredAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public SosRequest getSosRequest() {
        return sosRequest;
    }

    public void setSosRequest(
            SosRequest sosRequest
    ) {
        this.sosRequest = sosRequest;
    }

    public Guard getGuard() {
        return guard;
    }

    public void setGuard(Guard guard) {
        this.guard = guard;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(
            AssignmentStatus status
    ) {
        this.status = status;
    }

    public BigDecimal getDistanceMeters() {
        return distanceMeters;
    }

    public void setDistanceMeters(
            BigDecimal distanceMeters
    ) {
        this.distanceMeters = distanceMeters;
    }

    public Instant getOfferedAt() {
        return offeredAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(
            Instant respondedAt
    ) {
        this.respondedAt = respondedAt;
    }
}