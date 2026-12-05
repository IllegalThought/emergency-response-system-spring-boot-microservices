package com.campusnaksha.emergency.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateGuardRequest(

        @NotNull(message = "User ID is required")
        UUID userId,

        @NotBlank(message = "Employee number is required")
        @Size(
                max = 50,
                message = "Employee number must not exceed 50 characters"
        )
        String employeeNumber
) {
}