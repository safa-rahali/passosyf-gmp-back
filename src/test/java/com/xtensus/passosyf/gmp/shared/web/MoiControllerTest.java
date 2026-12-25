package com.xtensus.passosyf.gmp.shared.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.xtensus.passosyf.gmp.shared.security.KeycloakJwtConverter;
import com.xtensus.passosyf.gmp.shared.security.SecurityConfig;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MoiController.class)
@Import(SecurityConfig.class)
class MoiControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void refuseUnAppelSansJeton() throws Exception {
        mvc.perform(get("/api/v1/moi")).andExpect(status().isUnauthorized());
    }

    @Test
    void renvoieLUtilisateurEtSesRolesKeycloak() throws Exception {
        Jwt jeton = Jwt.withTokenValue("jeton")
                .header("alg", "RS256")
                .subject("3f1c6c1e-uuid-keycloak")
                .claim("preferred_username", "financier.gmp")
                .claim("name", "Financier Test")
                .claim("email", "financier.gmp")
                .claim("realm_access", Map.of("roles", List.of("GMP_FINANCIER", "offline_access")))
                .build();

        mvc.perform(get("/api/v1/moi").with(authentication(new KeycloakJwtConverter().convert(jeton))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identifiant").value("financier.gmp"))
                .andExpect(jsonPath("$.nomComplet").value("Financier Test"))
                .andExpect(jsonPath("$.roles.length()").value(2))
                .andExpect(jsonPath("$.roles[0]").value("GMP_FINANCIER"));
    }
}
