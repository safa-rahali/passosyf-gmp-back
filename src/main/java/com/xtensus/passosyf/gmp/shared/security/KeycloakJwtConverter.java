package com.xtensus.passosyf.gmp.shared.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Convertit un jeton Keycloak : les rôles du realm ({@code realm_access.roles})
 * deviennent des autorités {@code ROLE_*}, l'identifiant est {@code preferred_username}.
 */
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    static final String CLAIM_REALM_ACCESS = "realm_access";
    static final String CLAIM_ROLES = "roles";
    static final String CLAIM_IDENTIFIANT = "preferred_username";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String identifiant = jwt.hasClaim(CLAIM_IDENTIFIANT) ? jwt.getClaimAsString(CLAIM_IDENTIFIANT) : jwt.getSubject();
        return new JwtAuthenticationToken(jwt, roles(jwt), identifiant);
    }

    static Collection<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap(CLAIM_REALM_ACCESS);
        if (realmAccess == null || !(realmAccess.get(CLAIM_ROLES) instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .map(String::valueOf)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
