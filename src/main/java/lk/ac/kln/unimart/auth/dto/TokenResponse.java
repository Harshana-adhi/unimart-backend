package lk.ac.kln.unimart.auth.dto;

public record TokenResponse(
        String accessToken,
        long expiresInMinutes
) {}
