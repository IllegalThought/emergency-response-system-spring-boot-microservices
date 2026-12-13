package com.campusnaksha.emergency.dto;

import java.util.UUID;

public record AssignmentLink(
        UUID sosId,
        UUID guardId
) {
}