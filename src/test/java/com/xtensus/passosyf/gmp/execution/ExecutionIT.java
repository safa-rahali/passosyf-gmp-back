package com.xtensus.passosyf.gmp.execution;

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
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 7 : exécution du contrat d'Alpha (lot 911 : phases 911 et 912, lot 912 : phase 913), signé le 1er juin 2026. */
class ExecutionIT extends ApiIT {

    private static final String BASE = "/api/v1/execution/";

    private int marche;

    @BeforeEach
    void contratSigne() throws Exception {
        for (String role : List.of(Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI, Roles.LECTEUR)) {
            jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)").param(role.toLowerCase()).update();
        }
        String corps = "{\"appelOffresId\":902,\"contrat\":{\"code\":\"X-1\",\"libelle\":\"Contrat\",\"objet\":\"Objet\","
                + "\"dateSignature\":\"2026-06-01\",\"garanties\":{\"911\":365,\"912\":180}}}";
        marche = JsonPath.read(appeler(Roles.GESTIONNAIRE_CONTRAT, POST, "/api/v1/contrats", corps).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.contrat.id");
    }

    @AfterEach
    void nettoyer() {
        for (String table : List.of("gmp_document_lien", "gmp_avenant", "fichesuivitechnique", "ordreservice", "pv", "cautiondefinitive")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
        jdbc.sql("DELETE p FROM phase p JOIN lot l ON l.lotReference = p.lotReference WHERE l.lotType = 'Avenant'").update();
        jdbc.sql("DELETE FROM lot WHERE lotType = 'Avenant'").update();
        jdbc.sql("""
                UPDATE phase SET etatId = 16, phaseDateDemarrage = NULL, phaseAvancementTravauxPourcentage = 0, phaseDateFinalisationReelle = NULL,
                       phaseDateFinalisationSystem = NULL, phaseDateValidationReelle = NULL, phaseDateValidationSystem = NULL,
                       phasePenaliteRetardNombreJours = NULL WHERE appelOffreReference = 902""").update();
        jdbc.sql("UPDATE phase SET phaseDureeExecution = 120 WHERE phaseReference = 911").update();
        jdbc.sql("UPDATE lot SET etatId = 10, marcheReference = NULL, contratDureeGarantie = NULL WHERE appelOffreReference = 902").update();
        jdbc.sql("UPDATE appeloffres SET etatId = 8 WHERE appeloffresId = 902").update();
        for (String table : List.of("gmp_marche_phase", "gmp_marche", "marche")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
    }

    @Test
    void lOrdreDeServiceAttendLaCautionDefinitive() throws Exception {
        suivi(GET, "", null).andExpect(jsonPath("$.caution.requise").value(1654100.015)).andExpect(jsonPath("$.caution.suffisante").value(false))
                .andExpect(jsonPath("$.lots.length()").value(2)).andExpect(jsonPath("$.lots[0].phases[0].phase.montantTtc").value(13090000.149))
                .andExpect(jsonPath("$.lots[0].phases[0].phase.dureePrevue").value(120));
        ordre(911, "2026-06-10").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-EXEC-001"));
        caution("1000000");
        ordre(911, "2026-06-10").andExpect(jsonPath("$.code").value("GMP-EXEC-001"));
        caution("654100.015");
        ordre(911, "2026-05-31").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-EXEC-006"));
        fiche(911, "2026-06-20", false).andExpect(jsonPath("$.code").value("GMP-EXEC-003"));

        // La date saisie est respectée : l'ancienne application la remplaçait par celle du jour.
        String reponse = ordre(911, "2026-06-10").andExpect(status().isCreated())
                .andExpect(jsonPath("$.lots[0].phases[0].phase.dateDemarrage").value("2026-06-10")).andExpect(jsonPath("$.marche.etat").value("Signé"))
                .andReturn().getResponse().getContentAsString();
        ordre(911, "2026-06-11").andExpect(jsonPath("$.code").value("GMP-EXEC-002"));
        String chemin = "/ordres-service/" + JsonPath.read(reponse, "$.lots[0].phases[0].ordres[0].id");
        suivi(PUT, chemin, ordre("2026-06-12")).andExpect(jsonPath("$.lots[0].phases[0].phase.dateDemarrage").value("2026-06-12"));

        deposer(Roles.SUIVI, chemin).andExpect(status().isCreated());
        suivi(DELETE, chemin, null).andExpect(jsonPath("$.code").value("GMP-EXEC-014"));
        String documents = suivi(GET, chemin + "/documents", null).andExpect(jsonPath("$.length()").value(1)).andReturn().getResponse().getContentAsString();
        suivi(DELETE, chemin + "/documents/" + JsonPath.read(documents, "$[0].id"), null).andExpect(status().isNoContent());
        suivi(DELETE, chemin, null).andExpect(jsonPath("$.lots[0].phases[0].ordres").isEmpty())
                .andExpect(jsonPath("$.lots[0].phases[0].phase.dateDemarrage").isEmpty());
        // Le contrat garde ses ordres de service : il ne se supprime plus.
        ordre(911, "2026-06-10").andExpect(status().isCreated());
        appeler(Roles.GESTIONNAIRE_CONTRAT, DELETE, "/api/v1/contrats/" + marche, null).andExpect(jsonPath("$.code").value("GMP-CONTRAT-008"));
    }

    @Test
    void lesEtatsSuiventLesPhasesSansRevenirEnArriere() throws Exception {
        caution("1654100");
        demarrer(911, "2026-06-10");
        fiche(911, "2026-06-09", false).andExpect(jsonPath("$.code").value("GMP-EXEC-008"));
        fiche(911, "2999-01-01", false).andExpect(jsonPath("$.code").value("GMP-EXEC-008"));
        fiche(911, "2026-06-20", true).andExpect(status().isCreated()).andExpect(jsonPath("$.marche.etat").value("En cours"))
                .andExpect(jsonPath("$.lots[0].lot.etat").value("En cours")).andExpect(jsonPath("$.lots[1].lot.etat").value("Créé"))
                .andExpect(jsonPath("$.lots[0].phases[0].fiches[0].reserve").value(true));
        suivi(PUT, "/phases/911/avancement", "{\"avancement\":100}").andExpect(status().isBadRequest());
        suivi(PUT, "/phases/911/avancement", "{\"avancement\":40.5,\"dureePrevue\":30}")
                .andExpect(jsonPath("$.lots[0].phases[0].phase.avancement").value(40.5));
        valider(911, "2026-07-20", 0).andExpect(jsonPath("$.code").value("GMP-EXEC-005"));
        finaliser(911, "2026-06-19").andExpect(jsonPath("$.code").value("GMP-EXEC-009"));
        finaliser(912, "2026-07-15").andExpect(jsonPath("$.code").value("GMP-EXEC-003"));
        finaliser(911, "2026-07-20").andExpect(status().isOk()).andExpect(jsonPath("$.lots[0].phases[0].phase.avancement").value(100.0))
                .andExpect(jsonPath("$.lots[0].phases[0].dureeReelle").value(40)).andExpect(jsonPath("$.lots[0].lot.etat").value("En cours"));
        suivi(PUT, "/phases/911/avancement", "{\"avancement\":50}").andExpect(jsonPath("$.code").value("GMP-EXEC-004"));
        valider(911, "2026-07-19", 0).andExpect(jsonPath("$.code").value("GMP-EXEC-010"));
        valider(911, "2026-07-25", 40).andExpect(jsonPath("$.code").value("GMP-EXEC-012"));

        // 40 jours moins 4 d'interruption pour 30 prévus : 6 jours de retard, notés -6 comme dans l'ancienne application.
        valider(911, "2026-07-25", 4).andExpect(status().isOk()).andExpect(jsonPath("$.lots[0].phases[0].phase.ecartJours").value(-6))
                .andExpect(jsonPath("$.lots[0].phases[0].ordres[1].type").value("Fin"))
                .andExpect(jsonPath("$.lots[0].phases[0].dureeReelle").value(36));
        assertThat(jdbc.sql("SELECT pvLibelle FROM pv WHERE typePVId = 2 AND lotReference = 911").query(String.class).single()).isEqualTo("PV_L1-P1");

        // Le lot est finalisé alors que ses phases ont des états différents : l'ancienne application le laissait en cours.
        demarrer(912, "2026-07-21");
        fiche(912, "2026-07-22", false).andExpect(status().isCreated());
        finaliser(912, "2026-07-30").andExpect(jsonPath("$.lots[0].lot.etat").value("Finalisé")).andExpect(jsonPath("$.marche.etat").value("En cours"));
        valider(912, "2026-08-01", 0).andExpect(jsonPath("$.lots[0].lot.etat").value("Validé"));
        demarrer(913, "2026-06-10");
        fiche(913, "2026-06-20", false).andExpect(jsonPath("$.lots[0].lot.etat").value("Validé"));
        finaliser(913, "2026-07-01").andExpect(jsonPath("$.marche.etat").value("Finalisé"));
        valider(913, "2026-07-02", 0).andExpect(jsonPath("$.marche.etat").value("Validé"));
        appeler(Roles.LECTEUR, GET, "/api/v1/execution", null).andExpect(jsonPath("$[0].phasesValidees").value(3))
                .andExpect(jsonPath("$[0].avancement").value(100.0));
    }

    @Test
    void lesAvenantsSontNumerotesEtPlafonnesEnsemble() throws Exception {
        // 20 % de 13 900 000,125 HT.
        suivi(GET, "", null).andExpect(jsonPath("$.avenants.plafondHt").value(2780000.025));
        avenant(POST, "/avenants", "AV-1", "15").andExpect(status().isCreated()).andExpect(jsonPath("$.avenants.engageHt").value(2085000.019))
                .andExpect(jsonPath("$.avenants.resteHt").value(695000.006)).andExpect(jsonPath("$.lots[2].avenant.numero").value(1))
                .andExpect(jsonPath("$.lots[2].phases[0].phase.dureePrevue").value(30));
        avenant(POST, "/avenants", "AV-2", "6").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-EXEC-016"));
        avenant(POST, "/avenants", "LOT-EX-11", "1").andExpect(jsonPath("$.code").value("GMP-EXEC-019"));
        String reponse = avenant(POST, "/avenants", "AV-2", "5").andExpect(status().isCreated()).andExpect(jsonPath("$.lots[3].avenant.numero").value(2))
                .andReturn().getResponse().getContentAsString();
        int premier = JsonPath.read(reponse, "$.lots[2].lot.id");
        int second = JsonPath.read(reponse, "$.lots[3].lot.id");
        avenant(PUT, "/avenants/" + second, "AV-2B", "4").andExpect(jsonPath("$.lots[3].lot.code").value("AV-2B"));
        avenant(PUT, "/avenants/911", "X", "1").andExpect(status().isNotFound());

        // Les avenants ne changent ni l'appel d'offres, ni le montant initial du contrat.
        appeler(Roles.ADMIN, GET, "/api/v1/appels-offres/902/lots", null).andExpect(jsonPath("$.length()").value(3));
        appeler(Roles.LECTEUR, GET, "/api/v1/contrats/" + marche, null).andExpect(jsonPath("$.contrat.nombreLots").value(2))
                .andExpect(jsonPath("$.contrat.montantHt").value(13900000.125));

        deposer(Roles.GESTIONNAIRE_CONTRAT, "/avenants/" + premier).andExpect(status().isCreated());
        appeler(Roles.GESTIONNAIRE_CONTRAT, DELETE, BASE + marche + "/avenants/" + premier, null).andExpect(jsonPath("$.code").value("GMP-EXEC-014"));
        appeler(Roles.GESTIONNAIRE_CONTRAT, DELETE, BASE + marche + "/avenants/" + second, null).andExpect(jsonPath("$.lots.length()").value(3));

        caution("1654100");
        int phase = JsonPath.read(reponse, "$.lots[2].phases[0].phase.id");
        demarrer(phase, "2026-06-10");
        avenant(PUT, "/avenants/" + premier, "AV-1", "1").andExpect(jsonPath("$.code").value("GMP-EXEC-017"));
    }

    @Test
    void controleLesRolesLePerimetreEtLaResiliation() throws Exception {
        appeler(Roles.COMMISSION, GET, BASE + marche, null).andExpect(status().isForbidden());
        appeler(Roles.LECTEUR, POST, BASE + marche + "/phases/911/ordres-service", ordre("2026-06-10")).andExpect(status().isForbidden());
        appeler(Roles.GESTIONNAIRE_CONTRAT, POST, BASE + marche + "/phases/911/ordres-service", ordre("2026-06-10")).andExpect(status().isForbidden());
        appeler(Roles.SUIVI, DELETE, BASE + marche + "/avenants/1", null).andExpect(status().isForbidden());
        caution("1654100");
        // Une phase d'un autre contrat ne passe pas par l'URL de celui-ci.
        ordre(914, "2026-06-10").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("GMP-EXEC-404"));
        suivi(GET, "/fiches/1/documents", null).andExpect(status().isNotFound());

        jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE identifiant = ?").param(Roles.SUIVI.toLowerCase()).update();
        suivi(GET, "", null).andExpect(status().isNotFound());
        ordre(911, "2026-06-10").andExpect(status().isNotFound());
        appeler(Roles.SUIVI, GET, "/api/v1/execution", null).andExpect(jsonPath("$.length()").value(0));

        appeler(Roles.GESTIONNAIRE_CONTRAT, POST, "/api/v1/contrats/" + marche + "/resiliation", "{\"motifId\":2,\"date\":\"2026-06-10\"}")
                .andExpect(status().isOk());
        avenant(POST, "/avenants", "AV-1", "1").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GMP-CONTRAT-012"));
    }

    private void caution(String montant) {
        jdbc.sql("INSERT INTO cautiondefinitive (marcheReference, etatId, cautionDefinitveMontant, cautionDefinitveType) VALUES (:marche, 34, :montant, 'Marche')")
                .param("marche", marche).param("montant", montant).update();
    }

    private void demarrer(int phase, String date) throws Exception {
        ordre(phase, date).andExpect(status().isCreated());
    }

    private ResultActions ordre(int phase, String date) throws Exception {
        return suivi(POST, "/phases/" + phase + "/ordres-service", ordre(date));
    }

    private static String ordre(String date) {
        return "{\"libelle\":\"Démarrage\",\"dateEffet\":\"%s\",\"dateEdition\":\"2026-06-05\"}".formatted(date);
    }

    private ResultActions fiche(int phase, String date, boolean reserve) throws Exception {
        return suivi(POST, "/phases/" + phase + "/fiches",
                "{\"typeId\":1,\"libelle\":\"Visite\",\"objet\":\"Constat\",\"dateEdition\":\"%s\",\"reserve\":%s}".formatted(date, reserve));
    }

    private ResultActions finaliser(int phase, String date) throws Exception {
        return suivi(POST, "/phases/" + phase + "/finalisation", "{\"date\":\"" + date + "\"}");
    }

    private ResultActions valider(int phase, String date, int interruption) throws Exception {
        return suivi(POST, "/phases/" + phase + "/validation", "{\"date\":\"%s\",\"interruptionJours\":%d}".formatted(date, interruption));
    }

    private ResultActions avenant(HttpMethod methode, String chemin, String code, String pourcentage) throws Exception {
        return appeler(Roles.GESTIONNAIRE_CONTRAT, methode, BASE + marche + chemin, """
                {"code":"%s","libelle":"Travaux en plus","objet":"Travaux en plus","secteurId":1,"tvaId":4,"dureeExecution":30,"pourcentage":%s}"""
                .formatted(code, pourcentage));
    }

    private ResultActions suivi(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.SUIVI, methode, BASE + marche + chemin, corps);
    }

    private ResultActions deposer(String role, String chemin) throws Exception {
        return mvc.perform(multipart(BASE + marche + chemin + "/documents")
                .file(new MockMultipartFile("fichier", "piece.pdf", "application/pdf", "PDF".getBytes())).param("nom", "Pièce")
                .with(jwt().jwt(j -> j.subject(role.toLowerCase())).authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
