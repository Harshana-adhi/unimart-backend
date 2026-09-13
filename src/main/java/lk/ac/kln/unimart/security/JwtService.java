package lk.ac.kln.unimart.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final long accessMinutes;
    private final long refreshDays;

    public JwtService(JwtEncoder encoder,
                      @Value("${app.security.access-minutes}") long accessMinutes,
                      @Value("${app.security.refresh-days}") long refreshDays) {
        this.encoder = encoder;
        this.accessMinutes = accessMinutes;
        this.refreshDays = refreshDays;
    }

    public String generateToken(String universityEmail) {
        return buildToken(universityEmail, accessMinutes, ChronoUnit.MINUTES, "access");
    }

    public String generateRefreshToken(String universityEmail) {
        return buildToken(universityEmail, refreshDays, ChronoUnit.DAYS, "refresh");
    }

    public long getRefreshDays() {
        return refreshDays;
    }

    private String buildToken(String subject, long amount, ChronoUnit unit, String tokenType) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("unimart-backend")
                .issuedAt(now)
                .expiresAt(now.plus(amount, unit))
                .subject(subject)
                .claim("token_type", tokenType)
                .build();
        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}