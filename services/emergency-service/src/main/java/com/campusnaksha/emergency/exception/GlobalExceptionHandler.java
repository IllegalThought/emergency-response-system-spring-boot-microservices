
package com.campusnaksha.emergency.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(GuardAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleDuplicate(
            GuardAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.CONFLICT,
                "GUARD_ALREADY_EXISTS",
                ex.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(GuardNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(
            GuardNotFoundException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.NOT_FOUND,
                "GUARD_NOT_FOUND",
                ex.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        return build(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed.",
                request,
                errors
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleInvalidParameter(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.BAD_REQUEST,
                "INVALID_PARAMETER",
                "Invalid value for parameter: " + ex.getName(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "Malformed request body.",
                request,
                Map.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.CONFLICT,
                "DATA_INTEGRITY_VIOLATION",
                "Request conflicts with existing database data.",
                request,
                Map.of()
        );
    }

@ExceptionHandler(SosNotFoundException.class)
public ResponseEntity<ApiError> handleSosNotFound(
        SosNotFoundException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.NOT_FOUND,
            "SOS_NOT_FOUND",
            ex.getMessage(),
            request,
            Map.of()
    );
}


    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        return build(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have permission to perform this operation.",
                request,
                Map.of()
        );
    }

    private ResponseEntity<ApiError> build(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors
    ) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                error,
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(body);
    }

@ExceptionHandler(InvalidGuardAccountException.class)
public ResponseEntity<ApiError> handleInvalidGuardAccount(
        InvalidGuardAccountException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "INVALID_GUARD_ACCOUNT",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(GuardIdentityUnavailableException.class)
public ResponseEntity<ApiError> handleIdentityUnavailable(
        GuardIdentityUnavailableException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.SERVICE_UNAVAILABLE,
            "IDENTITY_SERVICE_UNAVAILABLE",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(GuardAvailabilityException.class)
public ResponseEntity<ApiError> handleGuardAvailability(
        GuardAvailabilityException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.CONFLICT,
            "GUARD_AVAILABILITY_CONFLICT",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(OptimisticLockingFailureException.class)
public ResponseEntity<ApiError> handleConcurrentUpdate(
        OptimisticLockingFailureException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.CONFLICT,
            "CONCURRENT_GUARD_UPDATE",
            "Guard data changed concurrently. Retry the request.",
            request,
            Map.of()
    );
}

@ExceptionHandler(NoAvailableGuardException.class)
public ResponseEntity<ApiError> handleNoAvailableGuard(
        NoAvailableGuardException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.CONFLICT,
            "NO_AVAILABLE_GUARD",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(SosAssignmentConflictException.class)
public ResponseEntity<ApiError> handleAssignmentConflict(
        SosAssignmentConflictException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.CONFLICT,
            "SOS_ASSIGNMENT_CONFLICT",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(AssignmentNotFoundException.class)
public ResponseEntity<ApiError> handleAssignmentNotFound(
        AssignmentNotFoundException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.NOT_FOUND,
            "ASSIGNMENT_NOT_FOUND",
            ex.getMessage(),
            request,
            Map.of()
    );
}

@ExceptionHandler(AssignmentResponseConflictException.class)
public ResponseEntity<ApiError> handleAssignmentResponseConflict(
        AssignmentResponseConflictException ex,
        HttpServletRequest request
) {
    return build(
            HttpStatus.CONFLICT,
            "ASSIGNMENT_RESPONSE_CONFLICT",
            ex.getMessage(),
            request,
            Map.of()
    );
}


}
