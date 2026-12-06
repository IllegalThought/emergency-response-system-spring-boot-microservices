package com.campusnaksha.emergency.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;

public interface GuardRepository extends JpaRepository<Guard, UUID> {

    Optional<Guard> findByUserId(UUID userId);

    Optional<Guard> findByEmployeeNumber(String employeeNumber);

    List<Guard> findAllByStatus(GuardStatus status);

    boolean existsByUserId(UUID userId);

    boolean existsByEmployeeNumber(String employeeNumber);
}