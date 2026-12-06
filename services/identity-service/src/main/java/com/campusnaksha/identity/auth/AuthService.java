
package com.campusnaksha.identity.auth;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.identity.auth.dto.LoginRequest;
import com.campusnaksha.identity.auth.dto.LoginResponse;
import com.campusnaksha.identity.auth.dto.RefreshTokenRequest;
import com.campusnaksha.identity.auth.dto.RegisterRequest;
import com.campusnaksha.identity.auth.dto.UserResponse;
import com.campusnaksha.identity.exception.AccountDisabledException;
import com.campusnaksha.identity.exception.EmailAlreadyExistsException;
import com.campusnaksha.identity.exception.InvalidCredentialsException;
import com.campusnaksha.identity.token.IssuedRefreshToken;
import com.campusnaksha.identity.token.RefreshToken;
import com.campusnaksha.identity.token.RefreshTokenService;
import com.campusnaksha.identity.user.User;
import com.campusnaksha.identity.user.UserRepository;
import com.campusnaksha.identity.user.UserRole;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    // ==========================================
    // 1. PUBLIC STUDENT REGISTRATION
    // ==========================================

    @Transactional
    public UserResponse register(RegisterRequest request) {

        return registerWithRole(
                request,
                UserRole.STUDENT
        );
    }

    // ==========================================
    // 2. ADMIN-CONTROLLED GUARD REGISTRATION
    // ==========================================

    /*
     * This method must only be exposed through
     * an ADMIN-protected controller.
     *
     * Public registration must never use this method.
     */
    @Transactional
    public UserResponse registerGuard(RegisterRequest request) {

        return registerWithRole(
                request,
                UserRole.GUARD
        );
    }

    // ==========================================
    // 3. SHARED REGISTRATION LOGIC
    // ==========================================

    /*
     * Shared logic for STUDENT and GUARD registration.
     *
     * Role is selected internally by the service,
     * never supplied by the public registration request.
     */
    private UserResponse registerWithRole(
            RegisterRequest request,
            UserRole role
    ) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(
                normalizedEmail
        )) {
            throw new EmailAlreadyExistsException(
                    normalizedEmail
            );
        }

        Instant now = Instant.now();

        User user = new User(
                UUID.randomUUID(),
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(
                        request.password()
                ),
                normalizePhone(request.phone()),
                role,
                true,
                now,
                now
        );

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    // ==========================================
    // 4. LOGIN
    // ==========================================

    /*
     * Not readOnly because login creates
     * a refresh token in the database.
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(
                        InvalidCredentialsException::new
                );

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw new InvalidCredentialsException();
        }

        if (!user.isEnabled()) {
            throw new AccountDisabledException();
        }

        String accessToken =
                jwtService.generateAccessToken(user);

        IssuedRefreshToken refreshToken =
                refreshTokenService.create(user);

        return new LoginResponse(
                accessToken,
                refreshToken.token(),
                "Bearer",
                jwtService.getAccessTokenExpiresInSeconds(),
                refreshToken.expiresIn()
        );
    }

    // ==========================================
    // 5. REFRESH TOKEN ROTATION
    // ==========================================

    /*
     * IMPORTANT:
     * This must remain transactional.
     *
     * RefreshTokenService is responsible
     * for validation and safe token rotation.
     *
     * Do not bypass its existing locking
     * or token-revocation logic.
     */
    @Transactional
    public LoginResponse refresh(
            RefreshTokenRequest request
    ) {

        RefreshToken existingToken =
                refreshTokenService.validate(
                        request.refreshToken()
                );

        User user = existingToken.getUser();

        IssuedRefreshToken rotatedToken =
                refreshTokenService.rotate(
                        request.refreshToken()
                );

        String accessToken =
                jwtService.generateAccessToken(user);

        return new LoginResponse(
                accessToken,
                rotatedToken.token(),
                "Bearer",
                jwtService.getAccessTokenExpiresInSeconds(),
                rotatedToken.expiresIn()
        );
    }

    // ==========================================
    // 6. LOGOUT
    // ==========================================

    @Transactional
    public void logout(String refreshToken) {

        refreshTokenService.revoke(refreshToken);
    }

    // ==========================================
    // 7. NORMALIZE PHONE
    // ==========================================

    private String normalizePhone(String phone) {

        if (phone == null || phone.isBlank()) {
            return null;
        }

        return phone.trim();
    }

    // ==========================================
    // 8. USER RESPONSE MAPPING
    // ==========================================

    /*
     * Never expose the password hash
     * in the API response.
     */
    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
