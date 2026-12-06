
package com.campusnaksha.emergency.dto;

import com.campusnaksha.emergency.entity.GuardStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateGuardStatusRequest(

        @NotNull
        GuardStatus status

) {
}
