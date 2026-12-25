package com.xtensus.passosyf.gmp.shared.web;

import java.util.Set;
import java.util.TreeSet;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Utilisateur connecté et ses rôles (remplace la session JSF et la lecture de LDAP). */
@RestController
@RequestMapping("/api/v1/moi")
public class MoiController {

    public record Moi(String identifiant, String nomComplet, String email, Set<String> roles) {
    }

    @GetMapping
    public Moi moi(JwtAuthenticationToken authentication) {
        var jwt = authentication.getToken();
        Set<String> roles = new TreeSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            roles.add(authority.getAuthority().replaceFirst("^ROLE_", ""));
        }
        return new Moi(authentication.getName(), jwt.getClaimAsString("name"), jwt.getClaimAsString("email"), roles);
    }
}
