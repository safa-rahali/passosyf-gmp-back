package com.xtensus.passosyf.gmp;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.mysql.MySQLContainer;

/** Tests d'API sur la base provisoire, partagée par toutes les classes de test qui en héritent. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiIT {

    @ServiceConnection
    protected static final MySQLContainer MYSQL = BaseMysql.provisoire();

    private static final FauxAlfresco ALFRESCO = new FauxAlfresco();

    static {
        MYSQL.start();
    }

    @DynamicPropertySource
    static void ged(DynamicPropertyRegistry registre) {
        registre.add("gmp.ged.url", ALFRESCO::url);
        registre.add("gmp.ged.utilisateur", () -> "test");
        registre.add("gmp.ged.mot-de-passe", () -> "test");
        registre.add("spring.mail.host", () -> "smtp.invalid");
        registre.add("gmp.notifications.expediteur", () -> "gmp@gmp.test");
        registre.add("gmp.notifications.envoi", () -> "1d");
    }

    @MockitoBean
    JwtDecoder jwtDecoder;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcClient jdbc;

    protected ResultActions appeler(String role, HttpMethod methode, String chemin, String corps) throws Exception {
        var requete = request(methode, chemin)
                .with(jwt().jwt(j -> j.subject(role.toLowerCase()).claim("preferred_username", role.toLowerCase()).claim("name", "Test " + role))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + role)));
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        }
        return mvc.perform(requete);
    }
}
