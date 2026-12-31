package com.ltm.Infravault.security;

import com.ltm.Infravault.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;

    private final String issuer;

    private final String audience;

    private final long expirationSeconds;

    public JwtService(
            JwtEncoder jwtEncoder,

            @Value("${infravault.jwt.issuer}")
            String issuer,

            @Value("${infravault.jwt.audience}")
            String audience,

            @Value("${infravault.jwt.expiration-seconds}")
            long expirationSeconds
    ) {

        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.audience = audience;
        this.expirationSeconds = expirationSeconds;
    }

    public String generateAccessToken(User user) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(issuer)

                .audience(List.of(audience))

                .subject(user.getId())

                .issuedAt(now)

                .expiresAt(
                        now.plusSeconds(expirationSeconds)
                )

                .claim(
                        "roles",
                        List.of(user.getRole().name())
                )

                .claim("token_use", "phase2-access")

                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
