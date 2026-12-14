package com.mutuelle.api.security;

import com.mutuelle.api.repository.PretRepository;
import com.mutuelle.api.repository.SortieRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Contrôles d'appartenance utilisés dans les {@code @PreAuthorize("@guard....")}.
 * Un membre n'accède qu'à ses propres données ; le bureau voit tout.
 */
@Component("guard")
public class AccessGuard {

    private final SortieRepository sortieRepository;
    private final PretRepository pretRepository;

    public AccessGuard(SortieRepository sortieRepository, PretRepository pretRepository) {
        this.sortieRepository = sortieRepository;
        this.pretRepository = pretRepository;
    }

    private Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        return null;
    }

    private boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    public boolean isBureau() {
        return hasRole("BUREAU");
    }

    /** Le membre connecté (session membre) est bien celui demandé. */
    public boolean isSelf(String membreId) {
        Jwt jwt = jwt();
        return jwt != null && membreId != null
                && "MEMBRE".equals(jwt.getClaimAsString("type"))
                && membreId.equals(jwt.getSubject());
    }

    public boolean isSelfOrBureau(String membreId) {
        return isBureau() || isSelf(membreId);
    }

    /** Session administration sur ce poste précis (ou SG, qui gère tous les postes). */
    public boolean isOwnPosteOrSg(String posteId) {
        if (hasRole("SECRETAIRE_GENERAL")) return true;
        Jwt jwt = jwt();
        return jwt != null && "ADMIN".equals(jwt.getClaimAsString("type"))
                && posteId != null && posteId.equals(jwt.getSubject());
    }

    public boolean ownsSortie(String sortieId) {
        if (sortieId == null) return false;
        return sortieRepository.findById(sortieId)
                .map(s -> s.getMembre() != null && isSelf(s.getMembre().getId()))
                .orElse(false);
    }

    public boolean ownsPret(String pretId) {
        if (pretId == null) return false;
        return pretRepository.findById(pretId)
                .map(p -> p.getMembre() != null && isSelf(p.getMembre().getId()))
                .orElse(false);
    }

    public boolean ownsPretOrBureau(String pretId) {
        return isBureau() || ownsPret(pretId);
    }
}
