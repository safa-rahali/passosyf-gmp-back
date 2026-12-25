package com.xtensus.passosyf.gmp.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Utilisateur de la requête : identifiant de connexion et nom complet (revendication {@code name}). */
@Component
public class UtilisateurCourant {

    public String identifiant() {
        return authentification().getName();
    }

    /** Nom complet, sinon l'identifiant. */
    public String nomComplet() {
        if (authentification() instanceof JwtAuthenticationToken jeton) {
            String nom = jeton.getToken().getClaimAsString("name");
            if (nom != null && !nom.isBlank()) {
                return nom;
            }
        }
        return identifiant();
    }

    /** @param role constante de {@link Roles} */
    public boolean aRole(String role) {
        return authentification().getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    private static Authentication authentification() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null) {
            throw new IllegalStateException("Aucun utilisateur connecté");
        }
        return authentification;
    }
}
