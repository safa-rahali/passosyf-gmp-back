package com.xtensus.passosyf.gmp.fournisseurs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Lot 2 : fournisseurs et liste rouge. */
class FournisseursIT extends ApiIT {

    private static final String BASE = "/api/v1/fournisseurs";
    private static final String FICHE = """
            {"raisonSociale":"%s","matriculeFiscal":"EX9","registreCommerce":"RC9","formeJuridiqueId":1,"capital":12345678,
             "dateCreation":"2015-03-01","rib":"000","affiliationCnss":"111","typesMarche":[1,3],"telephone":"70000000",
             "fax":"70000001","email":"a@exemple.test","siteWeb":"exemple.test","adresse":"Rue 1","codePostal":1000,
             "paysId":1,"gouvernoratId":%d,"villeId":1,"responsableNom":"N","responsablePrenom":"P",
             "responsableEmail":"r@exemple.test","responsableTelephone":"70000002"}""";

    @Autowired
    Fournisseurs fournisseurs;

    @Test
    void creeAvecUnCompteInactifPuisActiveModifieEtSupprime() throws Exception {
        String chemin = BASE + "/" + creer("Delta");
        gestionnaire(GET, chemin, null).andExpect(jsonPath("$.compteActif").value(false))
                .andExpect(jsonPath("$.identite.capital").value(12345678))
                .andExpect(jsonPath("$.identite.typesMarche.length()").value(2));
        gestionnaire(PUT, chemin + "/compte", "{\"actif\":true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.compteActif").value(true));
        gestionnaire(PUT, chemin, FICHE.formatted("Delta 2", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.identite.raisonSociale").value("Delta 2")).andExpect(jsonPath("$.compteActif").value(true));
        gestionnaire(DELETE, chemin, null).andExpect(status().isNoContent());
        gestionnaire(GET, chemin, null).andExpect(status().isNotFound());
    }

    @Test
    void refuseUneAdresseIncoherenteEtUnChampManquant() throws Exception {
        gestionnaire(POST, BASE, FICHE.formatted("X", 2)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("GMP-FOURN-002"));
        gestionnaire(POST, BASE, FICHE.formatted("", 1)).andExpect(status().isBadRequest());
    }

    @Test
    void neSupprimePasUnFournisseurAvecSoumission() throws Exception {
        int id = creer("Avec soumission");
        jdbc.sql("""
                INSERT INTO appeloffres (appeloffresId, modeReglementId, etatId, natureId, appelOffreCode)
                VALUES (900, 1, 1, 1, 'AO-900')""").update();
        jdbc.sql("INSERT INTO soumission (etatId, appelOffreReference, soumissionnaireReference) VALUES (48, 900, ?)").param(id).update();
        gestionnaire(DELETE, BASE + "/" + id, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-FOURN-003"));
    }

    @Test
    void laListeRougeExclutPendantLaPeriode() throws Exception {
        int id = creer("Exclu");
        String rouge = BASE + "/" + id + "/liste-rouge";
        gestionnaire(POST, rouge, "{\"motifId\":1,\"debut\":\"2026-05-10\",\"fin\":\"2026-05-01\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-FOURN-004"));
        gestionnaire(POST, rouge, "{\"motifId\":1,\"debut\":\"2020-05-01\",\"fin\":\"2020-05-31\"}").andExpect(status().isCreated());
        assertThat(fournisseurs.exclu(id, LocalDate.of(2020, 4, 30))).isFalse();
        assertThat(fournisseurs.exclu(id, LocalDate.of(2020, 5, 1))).isTrue();
        assertThat(fournisseurs.exclu(id, LocalDate.of(2020, 5, 31))).isTrue();
        assertThat(fournisseurs.exclu(id, LocalDate.of(2020, 6, 1))).isFalse();
        int exclusion = jdbc.sql("SELECT MAX(soumissionnaireBlackListId) FROM soumissionnaireblacklist").query(Integer.class).single();
        gestionnaire(PUT, rouge + "/" + exclusion, "{\"motifId\":1,\"debut\":\"2020-05-01\"}").andExpect(status().isOk());
        gestionnaire(GET, BASE + "/" + id, null).andExpect(jsonPath("$.exclu").value(true));
        // Une inscription ne se modifie qu'à travers son fournisseur.
        gestionnaire(DELETE, BASE + "/1/liste-rouge/" + exclusion, null).andExpect(status().isNotFound());
        gestionnaire(DELETE, rouge + "/" + exclusion, null).andExpect(status().isNoContent());
    }

    @Test
    void respecteLesRoles() throws Exception {
        for (String role : List.of(Roles.COMMISSION, Roles.SUIVI, Roles.FINANCIER)) {
            appeler(role, GET, BASE, null).andExpect(status().isForbidden());
        }
        for (String role : List.of(Roles.LECTEUR, Roles.GESTIONNAIRE_CONTRAT)) {
            appeler(role, GET, BASE, null).andExpect(status().isOk());
            appeler(role, PUT, BASE + "/1/compte", "{\"actif\":false}").andExpect(status().isForbidden());
            appeler(role, DELETE, BASE + "/1", null).andExpect(status().isForbidden());
            appeler(role, POST, BASE + "/1/liste-rouge", "{\"motifId\":1,\"debut\":\"2026-01-01\"}").andExpect(status().isForbidden());
        }
    }

    private int creer(String nom) throws Exception {
        return JsonPath.read(gestionnaire(POST, BASE, FICHE.formatted(nom, 1)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private org.springframework.test.web.servlet.ResultActions gestionnaire(org.springframework.http.HttpMethod m, String chemin,
                                                                            String corps) throws Exception {
        return appeler(Roles.GESTIONNAIRE_AO, m, chemin, corps);
    }
}
