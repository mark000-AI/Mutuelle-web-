package com.mutuelle.api.config;

import com.mutuelle.api.security.TokenService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Sécurité de l'API : authentification par jeton JWT (en-tête Authorization: Bearer).
 * Le flux SSE accepte aussi le jeton en paramètre ?access_token= (EventSource ne gère pas les en-têtes).
 *
 * Rôles : MEMBRE, BUREAU (tout poste), et l'intitulé du poste
 * (SECRETAIRE_GENERAL, TRESORIER, PRESIDENT, COMMISSAIRE_AUX_COMPTES).
 * Les routes accessibles aux membres vérifient l'appartenance via @PreAuthorize("@guard...").
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String SG = "SECRETAIRE_GENERAL";
    private static final String TR = "TRESORIER";
    private static final String PRES = "PRESIDENT";

    @Bean
    SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret (JWT_SECRET) doit faire au moins 32 caractères.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.ISSUER));
        return decoder;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(authorities);

        DefaultBearerTokenResolver tokenResolver = new DefaultBearerTokenResolver();
        tokenResolver.setAllowUriQueryParameter(true);

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .oauth2ResourceServer(o -> o
                .bearerTokenResolver(tokenResolver)
                .jwt(j -> j.jwtAuthenticationConverter(jwtConverter)))
            .authorizeHttpRequests(auth -> auth
                // --- Public ---
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login-membre", "/api/auth/login-administration").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/hello").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/error").permitAll()

                // --- Secrétaire général ---
                .requestMatchers(HttpMethod.POST, "/api/membres").hasRole(SG)
                .requestMatchers(HttpMethod.PUT, "/api/parametres").hasRole(SG)
                .requestMatchers(HttpMethod.POST, "/api/aides-parametres").hasRole(SG)
                .requestMatchers(HttpMethod.PUT, "/api/aides-parametres/**").hasRole(SG)
                .requestMatchers(HttpMethod.DELETE, "/api/aides-parametres/**").hasRole(SG)
                .requestMatchers("/api/exercices/ouvrir", "/api/exercices/ouvrir-force", "/api/exercices/cloturer").hasRole(SG)
                .requestMatchers("/api/sorties/*/accepter-sg", "/api/sorties/*/refuser-sg").hasRole(SG)
                .requestMatchers("/api/prets/*/appliquer-penalite").hasRole(SG)
                .requestMatchers(HttpMethod.POST, "/api/simulation/**").hasRole(SG)
                .requestMatchers(HttpMethod.DELETE, "/api/simulation/**").hasRole(SG)
                .requestMatchers("/api/prets/verifier-echeances").hasAnyRole(SG, PRES)

                // --- Trésorier ---
                .requestMatchers("/api/versements/*/accepter", "/api/versements/*/refuser").hasRole(TR)
                .requestMatchers("/api/sorties/*/accepter-tr", "/api/sorties/*/refuser-tr").hasRole(TR)
                .requestMatchers("/api/remboursements/*/valider", "/api/remboursements/*/refuser").hasRole(TR)
                .requestMatchers(HttpMethod.GET, "/api/remboursements/en-attente").hasRole(TR)

                // --- Lectures globales : tout le bureau ---
                .requestMatchers(HttpMethod.GET,
                        "/api/membres",
                        "/api/versements",
                        "/api/versements/en-attente",
                        "/api/sorties",
                        "/api/sorties/en-attente-sg",
                        "/api/sorties/en-attente-tr",
                        "/api/prets",
                        "/api/exercices",
                        "/api/postes",
                        "/api/postes/**").hasRole("BUREAU")

                // --- Le reste : connecté (appartenance vérifiée par @PreAuthorize) ---
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            );
        return http.build();
    }
}
