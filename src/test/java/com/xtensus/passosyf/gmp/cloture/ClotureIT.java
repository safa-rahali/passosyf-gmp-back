package com.xtensus.passosyf.gmp.cloture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ContratIT;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 9 : réceptions, garantie, interventions, décompte et clôture. */
class ClotureIT extends ContratIT {

    private static final String BASE = "/api/v1/cloture/";
    private static final String FACTURATION = "/api/v1/facturation/";

    @Test
    void leContratVaDeLaReceptionProvisoireALaCloture() throws Exception {
        etape("/lots/911/reception-provisoire", "2026-08-10").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CLOT-001"));
        validerLesPhases();
        etape("/lots/911/reception-provisoire", "2026-07-31").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        etape("/lots/911/reception-definitive", "2026-08-10").andExpect(jsonPath("$.code").value("GMP-CLOT-002"));
        etape("/lots/911/reception-provisoire", "2026-08-10").andExpect(status().isOk()).andExpect(jsonPath("$.lots[0].etatOrdre").value(5))
                .andExpect(jsonPath("$.lots[0].finGarantie").value("2027-08-10")).andExpect(jsonPath("$.lots[0].procesVerbaux.length()").value(1));
        assertThat(jdbc.sql("SELECT lotTotalPenaliteRetard FROM lot WHERE lotReference = 911").query(Integer.class).single()).isEqualTo(-20);
        etape("/lots/911/reception-provisoire", "2026-08-10").andExpect(jsonPath("$.code").value("GMP-CLOT-003"));
        etape("/reception-provisoire", "2026-08-12").andExpect(jsonPath("$.code").value("GMP-CLOT-005"));
        etape("/lots/912/reception-provisoire", "2026-08-12").andExpect(status().isOk());
        etape("/reception-definitive", "2026-08-12").andExpect(jsonPath("$.code").value("GMP-CLOT-002"));
        etape("/reception-provisoire", "2026-08-11").andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        etape("/reception-provisoire", "2026-08-12").andExpect(status().isOk()).andExpect(jsonPath("$.marche.etatOrdre").value(5));

        // Garantie de 365 jours en cours : seul l'administrateur y déroge, avec un motif.
        etape("/lots/911/reception-definitive", "2026-09-01").andExpect(jsonPath("$.code").value("GMP-CLOT-004"));
        jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)").param(Roles.ADMIN.toLowerCase()).update();
        String chemin = BASE + marche + "/lots/911/reception-definitive";
        appeler(Roles.ADMIN, POST, chemin, corpsEtape("2026-09-01", null)).andExpect(jsonPath("$.code").value("GMP-CLOT-004"));
        appeler(Roles.ADMIN, POST, chemin, corpsEtape("2026-09-01", "Accord des parties")).andExpect(status().isOk())
                .andExpect(jsonPath("$.lots[0].procesVerbaux[1].description").value("Accord des parties"));
        etape("/reception-definitive", "2026-09-02").andExpect(jsonPath("$.code").value("GMP-CLOT-006"));
        jdbc.sql("UPDATE periodegrantie SET periodeGrantieDuree = 10 WHERE lotId = 912").update();
        etape("/lots/912/reception-definitive", "2026-08-21").andExpect(jsonPath("$.code").value("GMP-CLOT-004"));
        etape("/lots/912/reception-definitive", "2026-08-22").andExpect(status().isOk());
        etape("/cloture", "2026-09-02").andExpect(jsonPath("$.code").value("GMP-CLOT-007"));
        etape("/reception-definitive", "2026-09-02").andExpect(status().isOk()).andExpect(jsonPath("$.decompte.definitif").value(true));
        etape("/cloture", "2026-09-01").andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        etape("/cloture", "2026-09-03").andExpect(status().isOk()).andExpect(jsonPath("$.marche.etat").value("Clôturé"))
                .andExpect(jsonPath("$.procesVerbaux.length()").value(3));
        etape("/cloture", "2026-09-03").andExpect(jsonPath("$.code").value("GMP-CLOT-003"));
        appeler(Roles.LECTEUR, GET, "/api/v1/cloture", null).andExpect(jsonPath("$[0].lotsDefinitifs").value(2));
    }

    @Test
    void lesInterventionsSeSaisissentPendantLaGarantie() throws Exception {
        intervention("2026-08-15", 1).andExpect(jsonPath("$.code").value("GMP-CLOT-009"));
        validerLesPhases();
        etape("/lots/911/reception-provisoire", "2026-08-10").andExpect(status().isOk());
        intervention("2026-08-09", 1).andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        intervention("2026-08-15", 99).andExpect(jsonPath("$.code").value("GMP-CLOT-010"));
        String reponse = intervention("2026-08-15", 1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.lots[0].interventions[0].intervention.demandeur").value("gmp_suivi")).andReturn().getResponse().getContentAsString();
        String chemin = "/interventions/" + JsonPath.read(reponse, "$.lots[0].interventions[0].intervention.id");
        suivi(POST, chemin + "/fiches", fiche("2026-08-14")).andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        reponse = suivi(POST, chemin + "/fiches", fiche("2026-08-16")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String cheminFiche = "/fiches-intervention/" + JsonPath.read(reponse, "$.lots[0].interventions[0].fiches[0].id");
        suivi(DELETE, chemin, null).andExpect(jsonPath("$.code").value("GMP-CLOT-011"));
        suivi(PUT, chemin, intervention("2026-08-17", 1, 3)).andExpect(jsonPath("$.code").value("GMP-CLOT-008"));
        suivi(PUT, chemin, intervention("2026-08-15", 1, 3)).andExpect(jsonPath("$.lots[0].interventions[0].intervention.statut").value("Résolue"));
        suivi(PUT, cheminFiche, fiche("2026-08-18")).andExpect(jsonPath("$.lots[0].interventions[0].fiches[0].date").value("2026-08-18"));
        suivi(GET, cheminFiche + "/documents", null).andExpect(status().isOk());
        suivi(DELETE, cheminFiche, null).andExpect(status().isOk());
        suivi(DELETE, chemin, null).andExpect(status().isOk()).andExpect(jsonPath("$.lots[0].interventions.length()").value(0));
    }

    @Test
    void leDecompteDeduitRetenuesPenalitesAvancesEtAcomptes() throws Exception {
        financier("/avances", avance(31, 10)).andExpect(status().isCreated());
        financier("/avances", avance(30, 5)).andExpect(status().isCreated());
        validerLesPhases();
        financier("/factures", """
                {"type":"FACTURE","intitule":"Facture","objet":"Laboratoires","dateEdition":"2026-08-03","phases":{"913":100}}""").andExpect(status().isCreated());
        // Lot 911 : TTC 14 280 000,149 ; phase 911 en retard de 20 jours. Seule l'avance accordée est déduite.
        String total = "$.decompte.lots[0].total";
        suivi(GET, "", null).andExpect(jsonPath("$.decompte.definitif").value(false)).andExpect(jsonPath(total + ".montant.garantie").value(1428000.015))
                .andExpect(jsonPath(total + ".montant.joursRetard").value(20)).andExpect(jsonPath(total + ".montant.penalite").value(261800.003))
                .andExpect(jsonPath(total + ".avances").value(1428000.015)).andExpect(jsonPath("$.decompte.lots[1].total.factures").value(2261000.0));
        jdbc.sql("UPDATE gmp_parametre SET valeur = NULL WHERE code = 'retenue_garantie_pourcentage'").update();
        try {
            suivi(GET, "", null).andExpect(jsonPath("$.decompte.tauxManquants[0]").value("retenue_garantie_pourcentage"))
                    .andExpect(jsonPath("$.decompte.total").isEmpty());
        } finally {
            jdbc.sql("UPDATE gmp_parametre SET valeur = 10 WHERE code = 'retenue_garantie_pourcentage'").update();
        }
    }

    @Test
    void controleLesRolesEtLePerimetre() throws Exception {
        appeler(Roles.COMMISSION, GET, BASE + marche, null).andExpect(status().isForbidden());
        appeler(Roles.FINANCIER, POST, BASE + marche + "/cloture", corpsEtape("2026-08-10", null)).andExpect(status().isForbidden());
        etape("/lots/914/reception-provisoire", "2026-08-10").andExpect(status().isNotFound());
        suivi(GET, "/pv-lots/1/documents", null).andExpect(status().isNotFound());
        jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE identifiant = ?").param(Roles.SUIVI.toLowerCase()).update();
        suivi(GET, "", null).andExpect(status().isNotFound());
        etape("/cloture", "2026-08-10").andExpect(status().isNotFound());
    }

    /** Phases validées le 1er août 2026 ; la première a 20 jours de retard. */
    private void validerLesPhases() throws Exception {
        financier("/cautions", """
                {"type":"MARCHE","banque":"Banque (exemple)","montant":1654100.015,"dateProduction":"2026-06-02","dateReception":"2026-06-04"}""")
                .andExpect(status().isCreated());
        for (int phase : new int[] {911, 912, 913}) {
            String chemin = "/api/v1/execution/" + marche + "/phases/" + phase;
            appeler(Roles.SUIVI, POST, chemin + "/ordres-service", "{\"libelle\":\"Début\",\"dateEffet\":\"2026-06-10\",\"dateEdition\":\"2026-06-05\"}")
                    .andExpect(status().isCreated());
            appeler(Roles.SUIVI, POST, chemin + "/fiches", """
                    {"typeId":1,"libelle":"Visite","objet":"Constat","dateEdition":"2026-06-20","reserve":false}""").andExpect(status().isCreated());
            appeler(Roles.SUIVI, PUT, chemin + "/avancement", "{\"avancement\":90,\"dureePrevue\":" + (phase == 911 ? 30 : 200) + "}")
                    .andExpect(status().isOk());
            appeler(Roles.SUIVI, POST, chemin + "/finalisation", "{\"date\":\"2026-07-30\"}").andExpect(status().isOk());
            appeler(Roles.SUIVI, POST, chemin + "/validation", "{\"date\":\"2026-08-01\",\"interruptionJours\":0}").andExpect(status().isOk());
        }
    }

    private ResultActions suivi(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.SUIVI, methode, BASE + marche + chemin, corps);
    }

    private ResultActions financier(String chemin, String corps) throws Exception {
        return appeler(Roles.FINANCIER, POST, FACTURATION + marche + chemin, corps);
    }

    private ResultActions etape(String chemin, String date) throws Exception {
        return suivi(POST, chemin, corpsEtape(date, null));
    }

    private static String corpsEtape(String date, String description) {
        return "{\"date\":\"%s\",\"libelle\":\"PV\",\"description\":%s}".formatted(date, description == null ? "null" : "\"" + description + "\"");
    }

    private ResultActions intervention(String date, int type) throws Exception {
        return suivi(POST, "/lots/911/interventions", intervention(date, type, 1));
    }

    private static String intervention(String date, int type, int statut) {
        return "{\"libelle\":\"Panne\",\"objet\":\"Éclairage\",\"dateDemande\":\"%s\",\"typeId\":%d,\"prioriteId\":1,\"statutId\":%d}"
                .formatted(date, type, statut);
    }

    private static String fiche(String date) {
        return "{\"date\":\"%s\",\"intervenant\":\"Atelier (exemple)\",\"commentaire\":\"Remplacement\"}".formatted(date);
    }

    private static String avance(int etat, int pourcentage) {
        return "{\"lotId\":911,\"intitule\":\"Avance\",\"dateDemande\":\"2026-06-02\",\"modeReglementId\":1,\"etatId\":%d,\"pourcentage\":%d}"
                .formatted(etat, pourcentage);
    }
}
