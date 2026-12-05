
package com.campusnaksha.identity.user;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.identity.exception.UserNotFoundException;

@RestController
@RequestMapping("/api/admin/users")
public class GuardEligibilityController {

    private final UserRepository userRepository;

    public GuardEligibilityController(
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
    }

    @GetMapping("/{userId}/guard-eligibility")
    @PreAuthorize("hasRole('ADMIN')")
    public GuardEligibilityResponse verifyGuard(
            @PathVariable UUID userId
    ) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(UserNotFoundException::new);

        return new GuardEligibilityResponse(
                user.getId(),
                user.getRole(),
                user.isEnabled()
        );
    }
}
