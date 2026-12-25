package com.xtensus.passosyf.gmp.parametrage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.parametrage.domain.CatalogueReferentiels;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 1 : API du paramétrage. */
class ParametrageIT extends ApiIT {

    private static final String BASE = "/api/v1/parametrage";
    private static final String REFERENTIELS = BASE + "/referentiels/";

    @Test
    void tousLesReferentielsSontLisibles() throws Exception {
        for (String code : CatalogueReferentiels.codes()) {
            appeler(Roles.LECTEUR, GET, REFERENTIELS + code, null).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").isNumber());
        }
        appeler(Roles.LECTEUR, GET, REFERENTIELS + "utilisateurs", null).andExpect(status().isNotFound());
    }

    @Test
    void lEcritureEtLesParametresSontReservesALAdministrateur() throws Exception {
        for (String role : List.of(Roles.GESTIONNAIRE_AO, Roles.COMMISSION, Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI,
                Roles.FINANCIER, Roles.LECTEUR)) {
            appeler(role, POST, REFERENTIELS + "fonctions", "{\"libelle\":\"X\"}").andExpect(status().isForbidden());
            appeler(role, PUT, REFERENTIELS + "fonctions/1", "{\"libelle\":\"X\"}").andExpect(status().isForbidden());
            appeler(role, DELETE, REFERENTIELS + "fonctions/1", null).andExpect(status().isForbidden());
            appeler(role, POST, BASE + "/categories-projet/1/criteres", "{\"critereId\":2}").andExpect(status().isForbidden());
            appeler(role, GET, BASE + "/parametres/generaux", null).andExpect(status().isForbidden());
        }
    }

    @Test
    void gereUnReferentielEtTraceLesActions() throws Exception {
        String reponse = admin(POST, REFERENTIELS + "villes", "{\"libelle\":\"  Sousse  \",\"gouvernoratId\":1}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.libelle").value("Sousse"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(reponse, "$.id");
        admin(PUT, REFERENTIELS + "villes/" + id, "{\"libelle\":\"Monastir\",\"gouvernoratId\":2}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.gouvernoratId").value(2));
        admin(DELETE, REFERENTIELS + "villes/" + id, null).andExpect(status().isNoContent());
        admin(GET, REFERENTIELS + "villes/" + id, null).andExpect(status().isNotFound());
        assertThat(jdbc.sql("SELECT traceTexte FROM trace WHERE traceTexte LIKE '%Ville : %' ORDER BY traceId")
                .query(String.class).list()).hasSize(3)
                .first().asString().contains("[Test GMP_ADMIN]", "Ville : Sousse");
    }

    @Test
    void refuseLesSaisiesInvalides() throws Exception {
        refuser(REFERENTIELS + "villes", "{\"libelle\":\"X\"}", 400, "GMP-PARAM-001");
        refuser(REFERENTIELS + "villes", "{\"libelle\":\"X\",\"gouvernoratId\":999}", 400, "GMP-PARAM-001");
        refuser(REFERENTIELS + "fonctions", "{\"libelle\":\"   \"}", 400, "GMP-PARAM-001");
        refuser(REFERENTIELS + "fonctions", "{\"libelle\":\"X\",\"fonctionId\":4}", 400, "GMP-PARAM-001");
        refuser(REFERENTIELS + "taux-tva", "{\"valeur\":101}", 400, "GMP-PARAM-001");
        refuser(REFERENTIELS + "etats", "{\"libelle\":\"X\"}", 409, "GMP-PARAM-004");
    }

    @Test
    void neSupprimeNiUnElementUtiliseNiUnElementProtege() throws Exception {
        admin(DELETE, REFERENTIELS + "pays/1", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-PARAM-002"));
        admin(DELETE, REFERENTIELS + "types-pv/8", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-PARAM-003"));
    }

    /** Le taux hérité est un nombre flottant : 5,5 reste 5,5. */
    @Test
    void conserveUnTauxDecimal() throws Exception {
        admin(POST, REFERENTIELS + "taux-tva", "{\"valeur\":5.5}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.valeur").value(5.5));
    }

    @Test
    void affecteUnCritereAvecSesPropresValeurs() throws Exception {
        String chemin = BASE + "/categories-projet/1/criteres";
        admin(POST, chemin, "{\"critereId\":2}").andExpect(status().isCreated())
                .andExpect(jsonPath("$[1].critereId").value(2)).andExpect(jsonPath("$[1].noteBareme").value(40))
                .andExpect(jsonPath("$[1].operateurId").value(1));
        refuser(chemin, "{\"critereId\":2}", 409, "GMP-PARAM-005");
        admin(PUT, chemin + "/2", "{\"operateurId\":1,\"eliminatoire\":true,\"noteBareme\":50,\"valeurLimite\":5}")
                .andExpect(status().isOk()).andExpect(jsonPath("$[1].noteBareme").value(50))
                .andExpect(jsonPath("$[1].eliminatoire").value(true));
        admin(GET, REFERENTIELS + "criteres/2", null).andExpect(jsonPath("$.noteBareme").value(40));
        admin(DELETE, REFERENTIELS + "criteres/2", null).andExpect(status().isConflict());
        admin(DELETE, chemin + "/2", null).andExpect(status().isNoContent());
        admin(DELETE, chemin + "/2", null).andExpect(status().isNotFound());
        refuser(BASE + "/categories-projet/99/criteres", "{\"critereId\":2}", 404, "GMP-PARAM-404");
    }

    @Test
    void modifieLesParametresSansToucherAuxLibelles() throws Exception {
        String modele = BASE + "/parametres/modele-ao";
        admin(GET, modele, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].libelle").value("lot_avance_pourcentage"));
        admin(PUT, modele + "/1", "{\"valeur\":12.5,\"contenu\":\"Avance\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.valeur").value(12.5)).andExpect(jsonPath("$.libelle").value("lot_avance_pourcentage"));
        admin(PUT, modele + "/1", "{\"valeur\":120}").andExpect(status().isBadRequest());
        admin(PUT, modele + "/99", "{\"valeur\":1}").andExpect(status().isNotFound());
        admin(GET, BASE + "/parametres/inconnu", null).andExpect(status().isNotFound());
    }

    private ResultActions admin(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.ADMIN, methode, chemin, corps);
    }

    private void refuser(String chemin, String corps, int statut, String code) throws Exception {
        admin(POST, chemin, corps).andExpect(status().is(statut)).andExpect(jsonPath("$.code").value(code));
    }
}
