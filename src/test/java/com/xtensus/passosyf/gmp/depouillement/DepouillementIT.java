package com.xtensus.passosyf.gmp.depouillement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.PdfDeTest;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 5 : dépouillement, à partir de copies de l'appel d'offres d'exemple 901 (deux lots, trois fournisseurs). */
class DepouillementIT extends ApiIT {

    private static final String BASE = "/api/v1/depouillements/";
    private static final String TOUTES = "{\"critereIds\":[1]}";
    private static final String NOTES = "{\"notes\":{\"2\":%d,\"3\":%d}}";
    private static final String AUCUNE = "{}";

    private static int decalage = 100_000;

    private int ao;
    private int lotA;
    private int lotB;

    /** Les copies dépouillées ne doivent pas être vues comme des contrats à conclure par les autres tests. */
    @AfterEach
    void ranger() {
        jdbc.sql("UPDATE appeloffres SET etatId = 4 WHERE appeloffresId = ?").param(ao).update();
    }

    @Test
    void vaDeLOuvertureALAttributionAuMoinsDisant() throws Exception {
        preparer("ATF");
        admin(PUT, "/lots/" + lotA + "/soumissions/1/notes", NOTES.formatted(40, 60)).andExpect(jsonPath("$.code").value("GMP-DEP-004"));
        admin(PUT, "/fournisseurs/1/pieces", TOUTES).andExpect(jsonPath("$.candidats[0].administratif").value("RETENUE"));
        admin(PUT, "/fournisseurs/2/pieces", TOUTES).andExpect(status().isOk());
        admin(PUT, "/fournisseurs/3/pieces", "{\"critereIds\":[]}").andExpect(jsonPath("$.candidats[2].administratif").value("ELIMINEE"));
        admin(PUT, "/fournisseurs/3/pieces", "{\"critereIds\":[2]}").andExpect(jsonPath("$.code").value("GMP-DEP-006"));
        admin(PUT, "/fournisseurs/3/pieces", TOUTES).andExpect(jsonPath("$.candidats[2].administratif").value("RETENUE"));
        admin(POST, "/pieces/validation", null).andExpect(jsonPath("$.etape").value("TECHNIQUE")).andExpect(jsonPath("$.lots[0].offres.length()").value(3));

        // 70 % est le seuil : l'atteindre ne suffit pas.
        noter(lotA, 1, 30, 40, "ELIMINEE");
        noter(lotA, 2, 30, 41, "RETENUE");
        noter(lotA, 3, 40, 60, "RETENUE");
        admin(PUT, notes(lotA, 1), NOTES.formatted(41, 60)).andExpect(jsonPath("$.code").value("GMP-DEP-007"));
        admin(PUT, notes(lotA, 1), "{\"notes\":{\"2\":40}}").andExpect(jsonPath("$.code").value("GMP-DEP-007"));
        noter(lotB, 1, 40, 60, "RETENUE");
        noter(lotB, 3, 40, 60, "RETENUE");
        valider(lotA, AUCUNE).andExpect(jsonPath("$.etape").value("TECHNIQUE"));
        valider(lotA, AUCUNE).andExpect(jsonPath("$.code").value("GMP-DEP-011"));
        valider(lotB, AUCUNE).andExpect(jsonPath("$.etape").value("FINANCIER"));

        admin(PUT, offre(lotA, 1), prixA("1", "1", 4)).andExpect(jsonPath("$.code").value("GMP-DEP-009"));
        admin(PUT, offre(lotA, 2), "{\"phases\":[]}").andExpect(status().isOk());
        admin(PUT, offre(lotA, 2), prixA("0", "1", 4)).andExpect(jsonPath("$.code").value("GMP-DEP-010"));
        // Plus de dix millions, sans TVA, à un millime d'écart : l'ancienne application aurait perdu ou confondu ces offres.
        admin(PUT, offre(lotA, 2), prixA("10000000.002", "5000000", 1)).andExpect(jsonPath("$.lots[0].offres[1].montantTtc").value(15000000.002));
        admin(PUT, offre(lotA, 3), prixA("10000000.001", "5000000", 1)).andExpect(status().isOk());
        valider(lotA, AUCUNE).andExpect(jsonPath("$.lots[0].issue").value("ATTRIBUE"))
                .andExpect(jsonPath("$.lots[0].attributaire").value("Fournisseur Gamma (exemple)"));

        // Égalité : la commission choisit et donne un motif.
        for (int fournisseur : new int[] {1, 3}) {
            admin(PUT, offre(lotB, fournisseur), prixB("900000.5")).andExpect(status().isOk());
        }
        valider(lotB, AUCUNE).andExpect(jsonPath("$.code").value("GMP-DEP-013"));
        valider(lotB, "{\"soumissionId\":" + soumission(3) + "}").andExpect(jsonPath("$.code").value("GMP-DEP-013"));
        valider(lotB, "{\"soumissionId\":" + soumission(3) + ",\"motif\":\"Délai plus court\"}").andExpect(jsonPath("$.etape").value("TERMINE"))
                .andExpect(jsonPath("$.lots[1].motif").value("Délai plus court")).andExpect(jsonPath("$.etat").value("Dépouillé"));
        assertThat(jdbc.sql("SELECT resultatType FROM resultat WHERE resultatReferenceLot IN (?, ?)").params(lotA, lotB)
                .query(String.class).list()).containsExactly("Accepter", "Accepter");
        admin(PUT, "/fournisseurs/1/pieces", TOUTES).andExpect(jsonPath("$.code").value("GMP-DEP-004"));

        // L'ancien rapport répétait le premier lot : chacun a ici ses offres et son résultat.
        String rapport = PdfDeTest.texte(admin(GET, "/pdf", null).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
        assertThat(rapport).contains("Résultat du dépouillement", "15 000 000,002", "15 000 000,001", "Délai plus court")
                .containsPattern("Lot LOT-EX-1 .*Lot LOT-EX-2 .*Soumissions retenues");
    }

    @Test
    void uneRelanceReclameLesPiecesManquantes() throws Exception {
        preparer("ATF");
        String relance = "{\"appelOffresId\":" + ao + ",\"fournisseurId\":1}";
        admin(GET, "/pdf", null).andExpect(jsonPath("$.code").value("GMP-DEP-015"));
        appeler(Roles.ADMIN, POST, "/api/v1/lettres/relance", relance).andExpect(jsonPath("$.code").value("GMP-DEP-014"));
        // Dossier déposé sur le portail, pas encore examiné.
        jdbc.sql("INSERT INTO soumission (appelOffreReference, soumissionnaireReference, etatId, soumissionRefLot) VALUES (?, 1, 48, 0)")
                .param(ao).update();
        appeler(Roles.ADMIN, POST, "/api/v1/lettres/relance", relance).andExpect(jsonPath("$.code").value("GMP-DEP-014"));
        admin(PUT, "/fournisseurs/1/pieces", "{\"critereIds\":[]}").andExpect(status().isOk());
        appeler(Roles.GESTIONNAIRE_AO, POST, "/api/v1/lettres/relance", relance).andExpect(status().isForbidden());
        appeler(Roles.COMMISSION, POST, "/api/v1/lettres/relance", relance).andExpect(status().isNotFound());
        String lettre = appeler(Roles.ADMIN, POST, "/api/v1/lettres/relance", relance).andExpect(status().isCreated())
                .andExpect(jsonPath("$.delaiHeures").value(48)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(lettre, "$.id");
        String piece = jdbc.sql("SELECT critereLibelle FROM critere WHERE critereId = 1").query(String.class).single();
        assertThat(PdfDeTest.texte(appeler(Roles.ADMIN, GET, "/api/v1/lettres/" + id + "/pdf", null).andReturn().getResponse()
                .getContentAsByteArray())).contains("REL-", "Fournisseur Alpha", "- " + piece, "48 heures").doesNotContain("{");
        assertThat(jdbc.sql("SELECT message FROM gmp_notification_envoi WHERE cle = ?").param("RELANCE:" + id + ":1").query(String.class).single())
                .contains(piece.replace("'", "&#39;"));
        appeler(Roles.FINANCIER, GET, "/api/v1/lettres/" + id + "/pdf", null).andExpect(status().isNotFound());
        admin(PUT, "/fournisseurs/1/pieces", TOUTES).andExpect(status().isOk());
        appeler(Roles.ADMIN, POST, "/api/v1/lettres/relance", relance).andExpect(jsonPath("$.code").value("GMP-DEP-014"));
    }

    @Test
    void ordreFinancierPuisTechnique() throws Exception {
        preparer("AFT");
        for (int f = 1; f <= 3; f++) {
            admin(PUT, "/fournisseurs/" + f + "/pieces", TOUTES).andExpect(status().isOk());
        }
        admin(POST, "/pieces/validation", null).andExpect(jsonPath("$.etape").value("FINANCIER"));
        admin(PUT, offre(lotB, 1), prixB("300")).andExpect(status().isOk());
        admin(PUT, offre(lotB, 2), prixB("100")).andExpect(status().isOk());
        admin(PUT, offre(lotB, 3), prixB("200")).andExpect(status().isOk());
        valider(lotA, AUCUNE).andExpect(jsonPath("$.lots[0].issue").value("INFRUCTUEUX"));
        valider(lotB, AUCUNE).andExpect(jsonPath("$.etape").value("TECHNIQUE")).andExpect(jsonPath("$.lots[1].offres[1].aSaisir").value(true))
                .andExpect(jsonPath("$.lots[1].offres[2].aSaisir").value(false));
        admin(PUT, notes(lotB, 3), NOTES.formatted(40, 60)).andExpect(jsonPath("$.code").value("GMP-DEP-009"));
        noter(lotB, 2, 10, 10, "ELIMINEE");
        valider(lotB, AUCUNE).andExpect(jsonPath("$.code").value("GMP-DEP-012"));
        noter(lotB, 3, 40, 60, "RETENUE");
        valider(lotB, AUCUNE).andExpect(jsonPath("$.etape").value("TERMINE"))
                .andExpect(jsonPath("$.lots[1].attributaire").value("Fournisseur Gamma (exemple)"));
    }

    @Test
    void sansDossierAccepteLAppelDOffresEstInfructueux() throws Exception {
        preparer("ATF");
        admin(POST, "/pieces/validation", null).andExpect(jsonPath("$.etape").value("TERMINE"))
                .andExpect(jsonPath("$.lots[0].issue").value("INFRUCTUEUX")).andExpect(jsonPath("$.lots[1].issue").value("INFRUCTUEUX"))
                .andExpect(jsonPath("$.etat").value("En dépouillement"));
    }

    @Test
    void seulsLesMembresDeLaCommissionDepouillent() throws Exception {
        copier();
        String commission = Roles.COMMISSION.toLowerCase();
        appeler(Roles.SUIVI, GET, "/api/v1/depouillements", null).andExpect(status().isForbidden());
        appeler(Roles.COMMISSION, GET, BASE + ao, null).andExpect(status().isNotFound());
        jdbc.sql("INSERT INTO utilisateurs (utilisateursMatricule, utilisateursLogin) VALUES (950, ?)").param(commission).update();
        jdbc.sql("INSERT INTO utilisateurscommission (commissionReference, utilisateursMatricule) VALUES (1, 950)").update();
        jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)")
                .param(Roles.GESTIONNAIRE_AO.toLowerCase()).update();
        try {
            appeler(Roles.GESTIONNAIRE_AO, GET, BASE + ao, null).andExpect(status().isOk()).andExpect(jsonPath("$.ecriture").value(false));
            appeler(Roles.GESTIONNAIRE_AO, POST, BASE + ao + "/ouverture", "{\"ordre\":\"ATF\"}").andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("GMP-DEP-001"));
            appeler(Roles.COMMISSION, POST, BASE + ao + "/ouverture", "{\"ordre\":\"ATF\"}").andExpect(status().isOk())
                    .andExpect(jsonPath("$.ecriture").value(true));
            appeler(Roles.COMMISSION, POST, BASE + ao + "/ouverture", "{\"ordre\":\"ATF\"}").andExpect(jsonPath("$.code").value("GMP-DEP-002"));
        } finally {
            jdbc.sql("DELETE FROM utilisateurscommission WHERE utilisateursMatricule = 950").update();
            jdbc.sql("DELETE FROM utilisateurs WHERE utilisateursMatricule = 950").update();
        }
    }

    @Test
    void lesPiecesDuPortailSeMontrentAleurEtape() throws Exception {
        String chemin = BASE + "901";
        appeler(Roles.ADMIN, GET, chemin, null).andExpect(jsonPath("$.ouvrable").value(true))
                .andExpect(jsonPath("$.candidats[0].documents").isEmpty());
        appeler(Roles.ADMIN, POST, chemin + "/ouverture", "{\"ordre\":\"ATF\"}")
                .andExpect(jsonPath("$.candidats[0].documents.length()").value(1));
        appeler(Roles.ADMIN, PUT, chemin + "/fournisseurs/1/pieces", TOUTES).andExpect(jsonPath("$.candidats[0].soumissionId").value(901));
        appeler(Roles.ADMIN, POST, chemin + "/pieces/validation", null)
                .andExpect(jsonPath("$.candidats[0].documents.length()").value(2))
                .andExpect(jsonPath("$.candidats[1].administratif").value("ELIMINEE"));
    }

    private void noter(int lot, int fournisseur, int note2, int note3, String evaluation) throws Exception {
        String filtre = "$.lots[*].offres[?(@.soumissionId == " + soumission(fournisseur) + ")].technique";
        String corps = admin(PUT, notes(lot, fournisseur), NOTES.formatted(note2, note3)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(corps, filtre)).element(lot == lotA ? 0 : 1).isEqualTo(evaluation);
    }

    private ResultActions valider(int lot, String corps) throws Exception {
        return admin(POST, "/lots/" + lot + "/validation", corps);
    }

    private String notes(int lot, int fournisseur) {
        return "/lots/" + lot + "/soumissions/" + soumission(fournisseur) + "/notes";
    }

    private String offre(int lot, int fournisseur) {
        return "/lots/" + lot + "/soumissions/" + soumission(fournisseur) + "/offre";
    }

    private String prixA(String phase1, String phase2, int tva) {
        return "{\"phases\":[%s,%s]}".formatted(prix(901, phase1, tva), prix(902, phase2, tva));
    }

    private String prixB(String montant) {
        return "{\"phases\":[%s]}".formatted(prix(903, montant, 4));
    }

    private static String prix(int phase, String montant, int tva) {
        return "{\"phaseId\":%d,\"montantHt\":%s,\"tvaId\":%d}".formatted(phase + decalage, montant, tva);
    }

    private int soumission(int fournisseur) {
        return jdbc.sql("SELECT soumissionReference FROM soumission WHERE appelOffreReference = ? AND soumissionnaireReference = ?")
                .params(ao, fournisseur).query(Integer.class).single();
    }

    private ResultActions admin(org.springframework.http.HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.ADMIN, methode, BASE + ao + chemin, corps);
    }

    private void preparer(String ordre) throws Exception {
        copier();
        admin(POST, "/ouverture", "{\"ordre\":\"" + ordre + "\"}").andExpect(status().isOk()).andExpect(jsonPath("$.etape").value("ADMINISTRATIF"))
                .andExpect(jsonPath("$.etat").value("En dépouillement"));
    }

    private void copier() {
        decalage += 1000;
        ao = 901 + decalage;
        lotA = 901 + decalage;
        lotB = 902 + decalage;
        jdbc.sql("""
                INSERT INTO appeloffres (appeloffresId, appelOffreCode, appelOffreIntitule, appelOffreObjet, natureId, modeReglementId,
                       appelOffreNbrLots, realisationId, etatId, appelOffreEtatPrincipale, cahierChargesGeneralReference)
                SELECT appeloffresId + :d, CONCAT('AO-', :d), appelOffreIntitule, appelOffreObjet, natureId, modeReglementId,
                       appelOffreNbrLots, realisationId, 3, 1, 901 FROM appeloffres WHERE appeloffresId = 901""").param("d", decalage).update();
        jdbc.sql("INSERT INTO commissionappeloffre (commissionReference, appelOffreReference) VALUES (1, ?)").param(ao).update();
        jdbc.sql("INSERT INTO appeloffresoumissionnaire (appelOffreReference, soumissionnaireReference) VALUES (:ao, 1), (:ao, 2), (:ao, 3)")
                .param("ao", ao).update();
        jdbc.sql("""
                INSERT INTO lot (lotReference, appelOffreReference, lotNumOrdre, etatId, lotCode, lotLibelle, secteurActiviteeId, lotNombrePhases,
                       tauxTVAId, lotPourcenntageNoteTechnique, lotEtatTechnique, lotEtatFinancier)
                SELECT lotReference + :d, :ao, lotNumOrdre, etatId, lotCode, lotLibelle, secteurActiviteeId, lotNombrePhases, tauxTVAId, 70,
                       'A faire', 'A faire' FROM lot WHERE appelOffreReference = 901""").param("d", decalage).param("ao", ao).update();
        jdbc.sql("""
                INSERT INTO phase (phaseReference, appelOffreReference, lotReference, phaseNumOrdre, etatId, phaseCode, tauxTVAId)
                SELECT phaseReference + :d, :ao, lotReference + :d, phaseNumOrdre, etatId, phaseCode, tauxTVAId
                FROM phase WHERE appelOffreReference = 901""").param("d", decalage).param("ao", ao).update();
    }
}
