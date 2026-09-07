package lk.ac.kln.unimart.auth.dto;

import lk.ac.kln.unimart.auth.entity.Role;

public record TokenResponse(
        String accessToken,
        long expiresInMinutes,
        Long userId,
        String universityEmail,
        String fullName,
        Role role
) {}