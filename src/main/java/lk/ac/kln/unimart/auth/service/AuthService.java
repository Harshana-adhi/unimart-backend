package lk.ac.kln.unimart.auth.service;

import lk.ac.kln.unimart.auth.dto.LoginRequest;
import lk.ac.kln.unimart.auth.dto.RegisterRequest;
import lk.ac.kln.unimart.auth.dto.TokenResponse;
import lk.ac.kln.unimart.auth.entity.User;
import lk.ac.kln.unimart.auth.repository.UserRepository;
import lk.ac.kln.unimart.common.exception.ConflictException;
import lk.ac.kln.unimart.common.exception.UnauthorizedException;
import lk.ac.kln.unimart.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {

    private static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtDecoder jwtDecoder;
    private final long accessMinutes;

    public AuthService(UserRepository users,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       JwtDecoder jwtDecoder,
                       @Value("${app.security.access-minutes}") long accessMinutes) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtDecoder = jwtDecoder;
        this.accessMinutes = accessMinutes;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = request.universityEmail().trim().toLowerCase();
        if (users.existsByUniversityEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User();
        user.setUniversityEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setEmailVerified(false);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        users.save(user);
    }

    public TokenResponse login(LoginRequest request) {
        User user = users.findByUniversityEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return toTokenResponse(user);
    }

    // Exchanges a still-valid refresh token (read from the httpOnly cookie by
    // the controller) for a fresh access token. Also used to rotate the
    // refresh cookie on every use, so a stolen-but-unused cookie has a
    // shrinking window of validity.
    public TokenResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new UnauthorizedException("Missing refresh token");
        }
        Jwt decoded;
        try {
            decoded = jwtDecoder.decode(refreshToken);
        } catch (JwtException e) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        if (!"refresh".equals(decoded.getClaimAsString("token_type"))) {
            throw new UnauthorizedException("Invalid token type");
        }
        User user = users.findByUniversityEmail(decoded.getSubject())
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        return toTokenResponse(user);
    }

    public ResponseCookie buildRefreshCookie(String universityEmail) {
        String refreshToken = jwtService.generateRefreshToken(universityEmail);
        return ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(Duration.ofDays(jwtService.getRefreshDays()))
                .build();
    }

    public ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    private TokenResponse toTokenResponse(User user) {
        String accessToken = jwtService.generateToken(user.getUniversityEmail());
        return new TokenResponse(accessToken, accessMinutes, user.getId(), user.getUniversityEmail(),
                user.getFullName(), user.getRole());
    }
}