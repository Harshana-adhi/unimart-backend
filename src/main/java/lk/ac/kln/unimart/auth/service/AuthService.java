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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long accessMinutes;

    public AuthService(UserRepository users,
                        PasswordEncoder passwordEncoder,
                        JwtService jwtService,
                        @Value("${app.security.access-minutes}") long accessMinutes) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
        String token = jwtService.generateToken(user.getUniversityEmail());
        return new TokenResponse(token, accessMinutes, user.getId(), user.getUniversityEmail(),
                user.getFullName(), user.getRole());
    }
}
