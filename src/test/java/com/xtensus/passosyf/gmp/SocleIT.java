package com.xtensus.passosyf.gmp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.xtensus.passosyf.gmp.shared.security.Roles;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/** Lot 0 : application complète sur MySQL 8.4, sans les tables héritées (dump de GMP attendu). */
@Testcontainers
@SpringBootTest(properties = "management.endpoint.health.show-details=always")
@AutoConfigureMockMvc
class SocleIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = BaseMysql.vide();

    @MockitoBean
    JwtDecoder jwtDecoder;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void renvoieLUtilisateurConnecte() throws Exception {
        mvc.perform(get("/api/v1/moi").with(jwt().jwt(j -> j.claim("preferred_username", "suivi.gmp"))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + Roles.SUIVI))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value(Roles.SUIVI));
    }

    @Test
    void refuseLesAppelsSansJeton() throws Exception {
        mvc.perform(get("/api/v1/moi")).andExpect(status().isUnauthorized());
    }

    /** La base n'est jamais annoncée conforme tant que les tables de GMP n'y sont pas. */
    @Test
    void laSanteSignaleLesTablesHeriteesManquantes() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.schema.status").value("DOWN"))
                .andExpect(jsonPath("$.components.schema.details.manquants.length()").value(110));
    }

    @Test
    void lesScriptsSontSuivis() {
        assertThat(jdbc.sql("SELECT version FROM gmp_schema_version ORDER BY version").query(String.class).list())
                .containsExactly("000", "001", "002", "003", "004", "005", "006", "007", "008");
    }
}
