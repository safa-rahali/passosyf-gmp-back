package com.xtensus.passosyf.gmp.contrats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 6 : contrats de l'appel d'offres d'exemple 902 (lots 911 et 912 attribués à Alpha, 913 à Gamma). */
class ContratsIT extends ApiIT {

    private static final String BASE = "/api/v1/contrats";
    private static final String DEUX_LOTS = "{\"911\":365,\"912\":180}";
    private static final String GAMMA = "{\"913\":90}";

    @BeforeEach
    void perimetre() {
        jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)")
                .param(Roles.GESTIONNAIRE_CONTRAT.toLowerCase()).update();
    }

    @AfterEach
    void retirerLesContrats() {
        jdbc.sql("DELETE FROM soumissionnaireblacklist WHERE soumissionnaireBlackListDecision = 'Test contrat'").update();
        jdbc.sql("UPDATE lot SET marcheReference = NULL, contratDureeGarantie = NULL WHERE appelOffreReference = 902").update();
        jdbc.sql("UPDATE appeloffres SET etatId = 8 WHERE appeloffresId = 902").update();
        for (String table : List.of("gmp_marche_phase", "gmp_marche", "marche", "gmp_notification_envoi")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
    }

    @Test
    void regroupeLesLotsDUnFournisseurEtConclutLAppelDOffres() throws Exception {
        contrat(GET, "/a-conclure", null).andExpect(jsonPath("$[0].appelOffresId").value(902)).andExpect(jsonPath("$[0].lots.length()").value(3))
                .andExpect(jsonPath("$[0].lots[0].montantTtc").value(14280000.149)).andExpect(jsonPath("$[0].lots[0].note").value(86.0));
        creer("C-1", "{\"911\":1,\"913\":1}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-003"));
        creer("C-1", "{\"901\":1}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-002"));
        creer("C-1", "{}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-002"));

        // Le montant exact vient de l'offre, au-delà de la précision des colonnes héritées.
        creer("C-1", DEUX_LOTS).andExpect(status().isCreated()).andExpect(jsonPath("$.contrat.montantTtc").value(16541000.149))
                .andExpect(jsonPath("$.contrat.montantHt").value(13900000.125)).andExpect(jsonPath("$.contrat.etat").value("Signé"))
                .andExpect(jsonPath("$.titulaire").value("Fournisseur Alpha (exemple)")).andExpect(jsonPath("$.contrat.nombreLots").value(2))
                .andExpect(jsonPath("$.lots[1].garantieJours").value(180)).andExpect(jsonPath("$.lots[1].montantTtc").value(2261000.0));
        assertThat(etatAppelOffres()).isEqualTo(8);
        creer("C-2", DEUX_LOTS).andExpect(jsonPath("$.code").value("GMP-CONTRAT-002"));
        creer(" c-1 ", GAMMA).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-001"));
        creer("C-2", GAMMA).andExpect(status().isCreated());
        assertThat(etatAppelOffres()).isEqualTo(9);
        contrat(GET, "/a-conclure", null).andExpect(jsonPath("$[?(@.appelOffresId == 902)]").isEmpty());
        contrat(GET, "", null).andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].titulaire").value("Fournisseur Gamma (exemple)"));
    }

    @Test
    void unLotInfructueuxNEmpechePasDeConclure() throws Exception {
        jdbc.sql("UPDATE gmp_decision_lot SET resultat_id = NULL WHERE lot_id = 913").update();
        jdbc.sql("UPDATE resultat SET resultatReferenceLot = NULL WHERE resultatReference = 913").update();
        try {
            creer("C-1", GAMMA).andExpect(jsonPath("$.code").value("GMP-CONTRAT-002"));
            creer("C-1", DEUX_LOTS).andExpect(status().isCreated());
            assertThat(etatAppelOffres()).isEqualTo(9);
        } finally {
            jdbc.sql("UPDATE gmp_decision_lot SET resultat_id = 913 WHERE lot_id = 913").update();
            jdbc.sql("UPDATE resultat SET resultatReferenceLot = 913 WHERE resultatReference = 913").update();
        }
    }

    @Test
    void refuseUneDateFutureEtUnFournisseurEnListeRouge() throws Exception {
        contrat(POST, "", corps("C-1", "2999-01-01", GAMMA)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-006"));
        contrat(POST, "", corps("C-1", "2026-06-01", "{\"913\":-1}")).andExpect(status().isBadRequest());
        jdbc.sql("""
                INSERT INTO soumissionnaireblacklist (soumissionnaireId, blackListeMotiftId, soumissionnaireBlackListDateDebut, soumissionnaireBlackListDecision)
                VALUES (3, 1, '2026-01-01', 'Test contrat')""").update();
        creer("C-1", GAMMA).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-004"));
    }

    @Test
    void corrigeResilieEtSupprimeUnContratSigne() throws Exception {
        int id = id(creer("C-1", DEUX_LOTS));
        int autre = id(creer("C-2", GAMMA));
        String chemin = "/" + id;
        contrat(PUT, chemin, donnees("C-2", "2026-06-02", DEUX_LOTS)).andExpect(jsonPath("$.code").value("GMP-CONTRAT-001"));
        contrat(PUT, chemin, donnees("C-1", "2026-06-02", "{\"911\":10}")).andExpect(jsonPath("$.code").value("GMP-CONTRAT-011"));
        contrat(PUT, chemin, donnees("C-1B", "2026-06-02", "{\"911\":10,\"912\":20}")).andExpect(jsonPath("$.contrat.code").value("C-1B"))
                .andExpect(jsonPath("$.contrat.dateSignature").value("2026-06-02")).andExpect(jsonPath("$.lots[0].garantieJours").value(10));

        contrat(POST, chemin + "/resiliation", "{\"motifId\":999,\"date\":\"2026-06-10\"}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-009"));
        contrat(POST, chemin + "/resiliation", "{\"motifId\":2,\"date\":\"2026-06-01\"}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-010"));
        contrat(POST, chemin + "/resiliation", "{\"motifId\":2,\"date\":\"2026-06-10\",\"objet\":\"Abandon\"}")
                .andExpect(jsonPath("$.contrat.etat").value("Résilié")).andExpect(jsonPath("$.modifiable").value(false))
                .andExpect(jsonPath("$.contrat.motifResiliation").value("Défaillance du titulaire"));
        contrat(PUT, chemin, donnees("C-1", "2026-06-02", DEUX_LOTS)).andExpect(jsonPath("$.code").value("GMP-CONTRAT-007"));
        contrat(DELETE, chemin, null).andExpect(jsonPath("$.code").value("GMP-CONTRAT-007"));

        // Un document joint interdit la suppression ; sans lui, le lot peut recevoir un nouveau contrat.
        deposer(autre).andExpect(status().isCreated());
        contrat(DELETE, "/" + autre, null).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-008"));
        String documents = contrat(GET, "/" + autre + "/documents", null).andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        contrat(GET, chemin + "/documents", null).andExpect(jsonPath("$.length()").value(0));
        contrat(DELETE, "/" + autre + "/documents/" + JsonPath.read(documents, "$[0].id"), null).andExpect(status().isNoContent());
        contrat(DELETE, "/" + autre, null).andExpect(status().isNoContent());
        assertThat(etatAppelOffres()).isEqualTo(8);
        creer("C-2", GAMMA).andExpect(status().isCreated());
    }

    @Test
    void annonceLAttributionSansPrevenirATortUnAutreAttributaire() throws Exception {
        int id = id(creer("C-1", DEUX_LOTS));
        contrat(POST, "/" + id + "/annonce", null).andExpect(jsonPath("$.contrat.notifieLe").isNotEmpty());
        contrat(POST, "/" + id + "/annonce", null).andExpect(status().isOk());
        // Alpha est titulaire, Beta n'a rien, Gamma attend son contrat pour un autre lot.
        assertThat(jdbc.sql("SELECT destinataire FROM gmp_notification_envoi ORDER BY id").query(String.class).list())
                .containsExactly("contact@alpha.exemple.test", "contact@beta.exemple.test");
        assertThat(jdbc.sql("SELECT message FROM gmp_notification_envoi ORDER BY id LIMIT 1").query(String.class).single())
                .contains("AO-EX-902 (Équipement de trois lycées (exemple))").contains("contrat C-1");
    }

    @Test
    void afficheUnContratHeriteEtRespecteLePerimetre() throws Exception {
        jdbc.sql("""
                INSERT INTO marche (marcheReference, etatId, natureId, marcheContratCode, marcheLibelle, marcheMontantTTC, marcheNombreLots)
                VALUES (5000, 22, 1, 'ANCIEN', 'Ancien contrat', 1130500, 1)""").update();
        jdbc.sql("UPDATE lot SET marcheReference = 5000 WHERE lotReference = 913").update();
        contrat(GET, "/5000", null).andExpect(jsonPath("$.titulaire").value("Fournisseur Gamma (exemple)"))
                .andExpect(jsonPath("$.contrat.montantTtc").value(1130500.0)).andExpect(jsonPath("$.modifiable").value(false));
        contrat(POST, "/5000/resiliation", "{\"motifId\":2,\"date\":\"2026-06-10\"}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-007"));
        creer("ancien", "{\"912\":1}").andExpect(jsonPath("$.code").value("GMP-CONTRAT-001"));

        appeler(Roles.COMMISSION, GET, BASE, null).andExpect(status().isForbidden());
        appeler(Roles.LECTEUR, POST, BASE, corps("C-9", "2026-06-01", GAMMA)).andExpect(status().isForbidden());
        jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE identifiant = ?").param(Roles.GESTIONNAIRE_CONTRAT.toLowerCase()).update();
        contrat(GET, "", null).andExpect(jsonPath("$.length()").value(0));
        contrat(GET, "/5000", null).andExpect(status().isNotFound());
        contrat(GET, "/5000/documents", null).andExpect(status().isNotFound());
        creer("C-9", "{\"912\":1}").andExpect(status().isNotFound());
    }

    private ResultActions creer(String code, String garanties) throws Exception {
        return contrat(POST, "", corps(code, "2026-06-01", garanties));
    }

    private static String corps(String code, String date, String garanties) {
        return "{\"appelOffresId\":902,\"contrat\":" + donnees(code, date, garanties) + "}";
    }

    private static String donnees(String code, String date, String garanties) {
        return "{\"code\":\"%s\",\"libelle\":\"Contrat\",\"objet\":\"Objet\",\"dateSignature\":\"%s\",\"garanties\":%s}".formatted(code, date, garanties);
    }

    private static int id(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.contrat.id");
    }

    private int etatAppelOffres() {
        return jdbc.sql("SELECT etatId FROM appeloffres WHERE appeloffresId = 902").query(Integer.class).single();
    }

    private ResultActions contrat(org.springframework.http.HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.GESTIONNAIRE_CONTRAT, methode, BASE + chemin, corps);
    }

    private ResultActions deposer(int id) throws Exception {
        return mvc.perform(multipart(BASE + "/" + id + "/documents").file(new MockMultipartFile("fichier", "contrat.pdf", "application/pdf", "PDF".getBytes()))
                .param("nom", "Contrat signé").with(jwt().jwt(j -> j.subject(Roles.GESTIONNAIRE_CONTRAT.toLowerCase()))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + Roles.GESTIONNAIRE_CONTRAT))));
    }
}
