package com.mutuelle.api.security;

import com.mutuelle.api.entity.Membre;
import com.mutuelle.api.entity.Poste;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Émet les jetons JWT (HS256) remis au frontend après connexion.
 * Claims :
 *  - sub      : id du membre (type MEMBRE) ou id du poste (type ADMIN)
 *  - type     : MEMBRE | ADMIN
 *  - roles    : MEMBRE, ou BUREAU + intitulé du poste (ex. TRESORIER)
 *  - membreId : id du membre connecté (ou occupant du poste)
 */
@Service
public class TokenService {

    public static final String ISSUER = "mutuelle-api";

    private final JwtEncoder encoder;
    private final Duration validity;

    public TokenService(JwtEncoder encoder,
                        @Value("${app.jwt.validity-hours:12}") long validityHours) {
        this.encoder = encoder;
        this.validity = Duration.ofHours(validityHours);
    }

    public String forMembre(Membre membre) {
        return encode(membre.getId(), "MEMBRE", List.of("MEMBRE"), membre.getId());
    }

    public String forPoste(Poste poste) {
        String occupant = poste.getMembre() != null ? poste.getMembre().getId() : null;
        return encode(poste.getId(), "ADMIN",
                List.of("BUREAU", poste.getIntitule().name()), occupant);
    }

    private String encode(String subject, String type, List<String> roles, String membreId) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(validity))
                .subject(subject)
                .claim("type", type)
                .claim("roles", roles);
        if (membreId != null) {
            claims.claim("membreId", membreId);
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
