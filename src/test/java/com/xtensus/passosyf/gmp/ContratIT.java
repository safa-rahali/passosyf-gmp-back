package com.xtensus.passosyf.gmp;

import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Contrat d'Alpha (lot 911 : phases 911 et 912, lot 912 : phase 913), signé le 1er juin 2026, défait après chaque test. */
public abstract class ContratIT extends ApiIT {

    protected int marche;

    @BeforeEach
    void contratSigne() throws Exception {
        for (String role : List.of(Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI, Roles.FINANCIER, Roles.LECTEUR)) {
            jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)").param(role.toLowerCase()).update();
        }
        String corps = "{\"appelOffresId\":902,\"contrat\":{\"code\":\"X-1\",\"libelle\":\"Contrat\",\"objet\":\"Objet\","
                + "\"dateSignature\":\"2026-06-01\",\"garanties\":{\"911\":365,\"912\":180}}}";
        marche = JsonPath.read(appeler(Roles.GESTIONNAIRE_CONTRAT, POST, "/api/v1/contrats", corps).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.contrat.id");
    }

    @AfterEach
    void nettoyer() {
        for (String table : List.of("gmp_document_lien", "ficheintervention", "intervention", "periodegrantie", "pvmarche",
                "gmp_avenant", "gmp_caution", "gmp_avance", "gmp_facture_ligne", "fichesuivitechnique", "ordreservice",
                "pv", "cautiondefinitive", "avance", "ligneficheverificationfacture", "ficheverificationfacture")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
        jdbc.sql("DELETE p FROM phase p JOIN lot l ON l.lotReference = p.lotReference WHERE l.lotType = 'Avenant'").update();
        jdbc.sql("DELETE FROM lot WHERE lotType = 'Avenant'").update();
        jdbc.sql("""
                UPDATE phase SET etatId = 16, phaseDateDemarrage = NULL, phaseAvancementTravauxPourcentage = 0,
                       phasePourcentagePaiementAcompte = 0, phaseDateFinalisationReelle = NULL,
                       phaseDateFinalisationSystem = NULL, phaseDateValidationReelle = NULL, phaseDateValidationSystem = NULL,
                       phasePenaliteRetardNombreJours = NULL WHERE appelOffreReference = 902""").update();
        jdbc.sql("UPDATE phase SET phaseDureeExecution = 120 WHERE phaseReference = 911").update();
        jdbc.sql("""
                UPDATE lot SET etatId = 10, marcheReference = NULL, contratDureeGarantie = NULL,
                       lotDateReceptionProvisoire = NULL, lotDateReceptionDefinitive = NULL, lotTotalPenaliteRetard = NULL WHERE appelOffreReference = 902""").update();
        jdbc.sql("UPDATE appeloffres SET etatId = 8 WHERE appeloffresId = 902").update();
        for (String table : List.of("gmp_marche_phase", "gmp_marche", "marche")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
    }
}
