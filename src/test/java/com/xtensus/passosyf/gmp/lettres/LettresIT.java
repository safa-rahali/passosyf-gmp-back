package com.xtensus.passosyf.gmp.lettres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ContratIT;
import com.xtensus.passosyf.gmp.PdfDeTest;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import org.junit.jupiter.api.Test;

/** Lot 10 : lettre d'acceptation et modèles. */
class LettresIT extends ContratIT {

    private static final String BASE = "/api/v1/lettres";
    private static final String MODELE = BASE + "/modeles/ACCEPTATION";

    @Test
    void laLettreDAcceptationGardeSonTexte() throws Exception {
        String corps = "{\"contratId\":" + marche + "}";
        appeler(Roles.SUIVI, POST, BASE + "/acceptation", corps).andExpect(status().isForbidden());
        int id = JsonPath.read(appeler(Roles.GESTIONNAIRE_CONTRAT, POST, BASE + "/acceptation", corps).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
        appeler(Roles.SUIVI, GET, BASE, null).andExpect(jsonPath("$[*].id").value(hasItem(id)));
        appeler(Roles.COMMISSION, GET, BASE, null).andExpect(jsonPath("$[*].id").value(not(hasItem(id))));

        appeler(Roles.GESTIONNAIRE_CONTRAT, GET, BASE + "/modeles", null).andExpect(status().isForbidden());
        appeler(Roles.ADMIN, PUT, MODELE, "{\"objet\":\"Objet\",\"corps\":\"{inconnu}\"}").andExpect(jsonPath("$.code").value("GMP-LET-004"));
        String avant = JsonPath.read(appeler(Roles.ADMIN, GET, BASE + "/modeles", null).andReturn().getResponse().getContentAsString(),
                "$[0].corps");
        try {
            appeler(Roles.ADMIN, PUT, MODELE, "{\"objet\":\"Nouveau\",\"corps\":\"Pour {fournisseur}\"}").andExpect(status().isOk());
            assertThat(texte(id)).contains("ACC-", "X-1", "TND", "toutes taxes comprises").doesNotContain("Nouveau", "{");
        } finally {
            jdbc.sql("UPDATE gmp_lettre_modele SET corps = ? WHERE type = 'ACCEPTATION'").param(avant).update();
        }

        jdbc.sql("UPDATE marche SET etatId = 28 WHERE marcheReference = ?").param(marche).update();
        appeler(Roles.ADMIN, POST, BASE + "/acceptation", corps).andExpect(jsonPath("$.code").value("GMP-LET-001"));
        jdbc.sql("DELETE FROM gmp_lettre WHERE id = ?").param(id).update();
    }

    private String texte(int id) throws Exception {
        return PdfDeTest.texte(appeler(Roles.LECTEUR, GET, BASE + "/" + id + "/pdf", null).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray());
    }
}
