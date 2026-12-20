package com.coffeehub.security;

import com.coffeehub.constant.AuthConstant;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/** Builds the signed session token: claims sub / emp / role / branch / iat / exp (contract section 1). */
@RequiredArgsConstructor
public class SessionTokenService {

    private final JwtEncoder encoder;

    /**
     * @param roleCode the employee's role code; informational only, the role is reloaded from the database on every request
     * @param branchId the current branch, or null to leave the {@code branch} claim out
     */
    public String issue(long accountId, long employeeId, String roleCode, Long branchId, Instant issuedAt,
            Instant expiresAt) {
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(String.valueOf(accountId))
                .claim(AuthConstant.CLAIM_EMPLOYEE, employeeId)
                .claim(AuthConstant.CLAIM_ROLE, roleCode)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt);
        if (branchId != null) {
            claims.claim(AuthConstant.CLAIM_BRANCH, branchId);
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
