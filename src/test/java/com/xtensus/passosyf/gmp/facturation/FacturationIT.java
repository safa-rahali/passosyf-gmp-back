package com.xtensus.passosyf.gmp.facturation;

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

/** Lot 8 : cautions, avances, acomptes et factures. */
class FacturationIT extends ContratIT {

    private static final String BASE = "/api/v1/facturation/";

    @Test
    void laCautionDuContratOuvreLExecution() throws Exception {
        caution("MARCHE", null, "1654100.016").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-FACT-002"));
        caution("MARCHE", null, "1000000").andExpect(status().isCreated()).andExpect(jsonPath("$.cautionMarche.reste").value(654100.015));
        demarrer().andExpect(jsonPath("$.code").value("GMP-EXEC-001"));
        String reponse = caution("MARCHE", null, "654100").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int seconde = JsonPath.read(reponse, "$.cautions[1].id");
        financier(PUT, "/cautions/" + seconde, caution("MARCHE", "null", "654100.015", "2026-06-04")).andExpect(jsonPath("$.cautionMarche.reste").value(0));
        financier(PUT, "/cautions/" + seconde, caution("MARCHE", "null", "1", "2999-01-01")).andExpect(jsonPath("$.code").value("GMP-FACT-007"));
        demarrer().andExpect(status().isCreated());
        financier(DELETE, "/cautions/" + seconde, null).andExpect(jsonPath("$.code").value("GMP-FACT-003"));
    }

    @Test
    void lesCautionsDAvanceEtDAvenantOntLeurPlafond() throws Exception {
        caution("AVANCE", null, "1").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-FACT-006"));
        // Le plafond d'une caution d'avance est propre au lot : l'ancienne application cumulait tout le contrat.
        caution("AVANCE", 911, "14280000.149").andExpect(status().isCreated());
        caution("AVANCE", 911, "1").andExpect(jsonPath("$.code").value("GMP-FACT-002"));
        caution("AVANCE", 912, "2261000").andExpect(status().isCreated()).andExpect(jsonPath("$.lots[1].cautionAvance.reste").value(0));
        caution("AVENANT", 911, "1").andExpect(jsonPath("$.code").value("GMP-FACT-006"));
        String reponse = appeler(Roles.GESTIONNAIRE_CONTRAT, POST, "/api/v1/execution/" + marche + "/avenants", """
                {"code":"AV-F","libelle":"Avenant","objet":"Avenant","secteurId":1,"tvaId":4,"dureeExecution":30,"pourcentage":5}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int avenant = JsonPath.read(reponse, "$.lots[2].lot.id");
        caution("AVENANT", avenant, "50000").andExpect(status().isCreated()).andExpect(jsonPath("$.cautionAvenants.engage").value(50000.0));
        // Aucune des deux ne compte pour commencer les travaux.
        demarrer().andExpect(jsonPath("$.code").value("GMP-EXEC-001"));
    }

    @Test
    void lesAvancesSontCumuleesParLotAvantLExecution() throws Exception {
        String reponse = avance(911, "12").andExpect(status().isCreated()).andExpect(jsonPath("$.avances[0].montantHt").value(1440000.015))
                .andExpect(jsonPath("$.avances[0].montantTtc").value(1713600.018)).andExpect(jsonPath("$.lots[0].avance.reste").value(8.0))
                .andReturn().getResponse().getContentAsString();
        avance(911, "5").andExpect(status().isCreated());
        avance(911, "4").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-FACT-002"));
        avance(912, "20").andExpect(status().isCreated());
        String chemin = "/avances/" + JsonPath.read(reponse, "$.avances[0].id");
        financier(PUT, chemin, avance(911, "15", 31)).andExpect(jsonPath("$.avances[0].etat").value("Accordée"));
        financier(PUT, chemin, avance(911, "15", 44)).andExpect(jsonPath("$.code").value("GMP-FACT-009"));
        commencer();
        avance(913, "1").andExpect(status().isConflict());
        avance(911, "0.1").andExpect(jsonPath("$.code").value("GMP-FACT-008"));
        financier(DELETE, chemin, null).andExpect(jsonPath("$.avances.length()").value(2));
    }

    @Test
    void laFactureDeduitLesAcomptes() throws Exception {
        facture("ACOMPTE", "{\"911\":10}").andExpect(jsonPath("$.code").value("GMP-FACT-013"));
        commencer();
        suivi(PUT, "/phases/911/avancement", "{\"avancement\":60,\"dureePrevue\":30}").andExpect(status().isOk());
        facture("ACOMPTE", "{\"911\":60.01}").andExpect(jsonPath("$.code").value("GMP-FACT-014"));
        facture("ACOMPTE", "{\"911\":40}").andExpect(status().isCreated()).andExpect(jsonPath("$.factures[0].lignes[0].montantTtc").value(5236000.06))
                .andExpect(jsonPath("$.lots[0].phases[0].acompteMaximal").value(20.0));
        facture("ACOMPTE", "{\"911\":21}").andExpect(jsonPath("$.code").value("GMP-FACT-014"));
        String reponse = facture("ACOMPTE", "{\"911\":20}").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(acomptesNotes()).isEqualTo("60");
        int second = JsonPath.read(reponse, "$.factures[1].id");
        // L'ancienne application remettait tous les acomptes de la phase à zéro.
        financier(DELETE, "/factures/" + second, null).andExpect(jsonPath("$.lots[0].phases[0].acomptePourcentage").value(40.0));
        assertThat(acomptesNotes()).isEqualTo("40");

        facture("FACTURE", "{\"911\":100}").andExpect(jsonPath("$.code").value("GMP-FACT-011"));
        suivi(POST, "/phases/911/finalisation", "{\"date\":\"2026-07-01\"}").andExpect(status().isOk());
        suivi(POST, "/phases/911/validation", "{\"date\":\"2026-07-02\",\"interruptionJours\":0}").andExpect(status().isOk());
        reponse = facture("FACTURE", "{\"911\":0}").andExpect(status().isCreated()).andExpect(jsonPath("$.factures[1].lignes[0].pourcentage").value(100.0))
                .andExpect(jsonPath("$.factures[1].lignes[0].montantTtc").value(13090000.149))
                .andExpect(jsonPath("$.factures[1].lignes[0].acomptesTtc").value(5236000.06)).andReturn().getResponse().getContentAsString();
        facture("FACTURE", "{\"911\":0}").andExpect(jsonPath("$.code").value("GMP-FACT-012"));
        facture("ACOMPTE", "{\"911\":1}").andExpect(jsonPath("$.code").value("GMP-FACT-012"));
        appeler(Roles.LECTEUR, GET, "/api/v1/facturation", null).andExpect(jsonPath("$[0].factureTtc").value(13090000.149));

        int acompte = JsonPath.read(reponse, "$.factures[0].id");
        int facture = JsonPath.read(reponse, "$.factures[1].id");
        financier(DELETE, "/factures/" + acompte, null).andExpect(jsonPath("$.code").value("GMP-FACT-016"));
        financier(PUT, "/factures/" + facture, """
                {"numero":"F-1","intitule":"Facture","objet":"Mobilier","dateEdition":"2026-07-03","etatId":45}""")
                .andExpect(jsonPath("$.factures[1].etat").value("Approuvée"));
        financier(DELETE, "/factures/" + facture, null).andExpect(jsonPath("$.code").value("GMP-FACT-015"));
    }

    @Test
    void controleLesRolesEtLePerimetre() throws Exception {
        appeler(Roles.COMMISSION, GET, BASE + marche, null).andExpect(status().isForbidden());
        appeler(Roles.SUIVI, POST, BASE + marche + "/cautions", caution("MARCHE", "null", "1", "2026-06-04")).andExpect(status().isForbidden());
        facture("ACOMPTE", "{\"914\":10}").andExpect(status().isNotFound());
        facture("ACOMPTE", "{\"911\":10,\"913\":10}").andExpect(jsonPath("$.code").value("GMP-FACT-010"));
        financier(GET, "/factures/1/documents", null).andExpect(status().isNotFound());
        jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE identifiant = ?").param(Roles.FINANCIER.toLowerCase()).update();
        financier(GET, "", null).andExpect(status().isNotFound());
        caution("MARCHE", null, "1").andExpect(status().isNotFound());
    }

    /** Caution, ordre de service et première fiche de suivi de la phase 911. */
    private void commencer() throws Exception {
        caution("MARCHE", null, "1654100.015").andExpect(status().isCreated());
        demarrer().andExpect(status().isCreated());
        suivi(POST, "/phases/911/fiches", """
                {"typeId":1,"libelle":"Visite","objet":"Constat","dateEdition":"2026-06-20","reserve":false}""").andExpect(status().isCreated());
    }

    private ResultActions demarrer() throws Exception {
        return suivi(POST, "/phases/911/ordres-service", "{\"libelle\":\"Début\",\"dateEffet\":\"2026-06-10\",\"dateEdition\":\"2026-06-05\"}");
    }

    private ResultActions suivi(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.SUIVI, methode, "/api/v1/execution/" + marche + chemin, corps);
    }

    private ResultActions financier(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.FINANCIER, methode, BASE + marche + chemin, corps);
    }

    private ResultActions caution(String type, Integer lot, String montant) throws Exception {
        return financier(POST, "/cautions", caution(type, String.valueOf(lot), montant, "2026-06-04"));
    }

    private static String caution(String type, String lot, String montant, String reception) {
        return "{\"type\":\"%s\",\"lotId\":%s,\"banque\":\"Banque (exemple)\",\"montant\":%s,\"dateProduction\":\"2026-06-02\",\"dateReception\":\"%s\"}"
                .formatted(type, lot, montant, reception);
    }

    private ResultActions avance(int lot, String pourcentage) throws Exception {
        return financier(POST, "/avances", avance(lot, pourcentage, 30));
    }

    private static String avance(int lot, String pourcentage, int etat) {
        return "{\"lotId\":%d,\"intitule\":\"Avance\",\"dateDemande\":\"2026-06-02\",\"modeReglementId\":1,\"etatId\":%d,\"pourcentage\":%s}"
                .formatted(lot, etat, pourcentage);
    }

    private ResultActions facture(String type, String phases) throws Exception {
        return financier(POST, "/factures", "{\"type\":\"%s\",\"intitule\":\"Projet\",\"objet\":\"Mobilier\",\"dateEdition\":\"2026-07-03\",\"phases\":%s}"
                .formatted(type, phases));
    }

    private String acomptesNotes() {
        return jdbc.sql("SELECT phasePourcentagePaiementAcompte FROM phase WHERE phaseReference = 911").query(String.class).single().replace(".0", "");
    }
}
