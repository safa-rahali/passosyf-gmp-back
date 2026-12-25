package com.xtensus.passosyf.gmp.appelsoffres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.ResultActions;

/** Lot 3 : appels d'offres, lots, phases, cahiers, publication, périmètre, documents. */
class AppelsOffresIT extends ApiIT {

    private static final String BASE = "/api/v1/appels-offres";
    private static final String AO = """
            {"code":"%s","intitule":"I","objet":"O","natureId":1,"modeReglementId":1,"prixDocument":50.5,"nombreLots":%d,
             "coutEstime":1000000,"datePublication":"2026-02-01","dateLimiteRetrait":"2026-02-20",
             "dateLimiteRemise":"2026-03-01","dateOuverturePlis":"%s"}""";
    private static final String LOT = """
            {"code":"%s","libelle":"L","objet":"O","secteurId":1,"nombrePhases":%d,"dureeExecution":90,"montantHt":1000.5,"tvaId":4}""";
    private static final String PHASE = "{\"code\":\"P\",\"libelle\":\"L\",\"objet\":\"O\",\"montantHt\":100,\"tvaId\":4}";

    private static int suite;

    /** Les comptes de test portent le nom de leur rôle ; l'autorité 75 leur est attribuée. */
    @BeforeEach
    void perimetre() {
        for (String role : new String[] {Roles.GESTIONNAIRE_AO, Roles.LECTEUR}) {
            jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)").param(role.toLowerCase()).update();
        }
    }

    @Test
    void neProposeQueLesDossiersValidesDuPerimetre() throws Exception {
        gestionnaire(GET, BASE + "/dossiers-ppm", null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id in [2, 4, 5, 6])]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == 7)]").isNotEmpty());
        appeler(Roles.ADMIN, GET, BASE + "/dossiers-ppm", null).andExpect(jsonPath("$[?(@.id == 4)]").isNotEmpty());
        gestionnaire(POST, BASE + "/dossiers-ppm/4", AO.formatted("HORS", 1, "2026-03-02")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-AO-004"));
    }

    @Test
    void vaDeLaCreationALaPublication() throws Exception {
        int dossier = dossier(75);
        gestionnaire(POST, BASE + "/dossiers-ppm/" + dossier, AO.formatted("PUB", 1, "2026-02-28")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("GMP-AO-002"));
        int id = creer("PUB", 1, dossier);
        String ao = BASE + "/" + id;
        gestionnaire(POST, BASE + "/dossiers-ppm/" + dossier, AO.formatted("PUB2", 1, "2026-03-02"))
                .andExpect(jsonPath("$.code").value("GMP-AO-004"));
        gestionnaire(POST, BASE + "/dossiers-ppm/" + dossier(75), AO.formatted("PUB", 1, "2026-03-02"))
                .andExpect(jsonPath("$.code").value("GMP-AO-001"));
        gestionnaire(GET, ao + "/parametres", null).andExpect(jsonPath("$.length()").value(5));

        gestionnaire(PUT, ao + "/fournisseurs", "{\"fournisseurs\":[1]}").andExpect(jsonPath("$.code").value("GMP-AO-010"));
        gestionnaire(POST, ao + "/publication", null).andExpect(jsonPath("$.code").value("GMP-AO-010"));
        gestionnaire(PUT, ao + "/cahier", "{\"id\":" + cahier() + "}").andExpect(status().isOk())
                .andExpect(jsonPath("$.appelOffres.etatId").value(1));
        gestionnaire(PUT, ao + "/commission", "{\"id\":1}").andExpect(jsonPath("$.appelOffres.etatId").value(2))
                .andExpect(jsonPath("$.commission").value("Commission Travaux"));
        gestionnaire(PUT, ao + "/commission", "{\"id\":2}").andExpect(jsonPath("$.code").value("GMP-AO-013"));

        gestionnaire(POST, ao + "/publication", null).andExpect(jsonPath("$.code").value("GMP-AO-011"));
        String lots = ao + "/lots";
        int lot = JsonPath.read(corps(gestionnaire(POST, lots, LOT.formatted("L-PUB", 2)).andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].montantTtc").value(1190.595)).andExpect(jsonPath("$[0].noteTechnique").value(70))), "$[0].id");
        gestionnaire(POST, lots, LOT.formatted("L-PUB-2", 1)).andExpect(jsonPath("$.code").value("GMP-AO-008"));
        String phases = lots + "/" + lot + "/phases";
        gestionnaire(POST, phases, PHASE).andExpect(status().isCreated());
        gestionnaire(POST, ao + "/publication", null).andExpect(jsonPath("$.code").value("GMP-AO-012"));
        gestionnaire(POST, phases, PHASE).andExpect(jsonPath("$[1].numero").value(2)).andExpect(jsonPath("$[1].montantTtc").value(119));
        gestionnaire(DELETE, lots + "/" + lot, null).andExpect(jsonPath("$.code").value("GMP-AO-007"));

        gestionnaire(POST, ao + "/publication", null).andExpect(status().isOk()).andExpect(jsonPath("$.publiable").value(false))
                .andExpect(jsonPath("$.appelOffres.lotsComplets").value(true));
        // Après publication : corrections permises, structure figée.
        gestionnaire(PUT, lots + "/" + lot, LOT.formatted("L-PUB", 2)).andExpect(status().isOk());
        gestionnaire(PUT, lots + "/" + lot, LOT.formatted("L-PUB", 3)).andExpect(jsonPath("$.code").value("GMP-AO-006"));
        gestionnaire(DELETE, ao, null).andExpect(jsonPath("$.code").value("GMP-AO-007"));
        gestionnaire(PUT, ao + "/avis", "{\"avis\":\"Texte\"}").andExpect(jsonPath("$.appelOffres.avis").value("Texte"));

        gestionnaire(POST, ao + "/annulation", "{\"date\":\"2026-02-15\",\"raison\":\"Budget\",\"description\":\"D\"}")
                .andExpect(jsonPath("$.appelOffres.annulation").value("(Date annulation : 15/02/2026)(Raison : Budget)(Description : D)"))
                .andExpect(jsonPath("$.modifiable").value(false));
        gestionnaire(PUT, ao, AO.formatted("PUB", 1, "2026-03-02")).andExpect(jsonPath("$.code").value("GMP-AO-005"));
    }

    @Test
    void refuseDInviterUnFournisseurEnListeRouge() throws Exception {
        String ao = BASE + "/" + creer("ROUGE", 1, dossier(75));
        gestionnaire(PUT, ao + "/cahier", "{\"id\":" + cahier() + "}").andExpect(status().isOk());
        jdbc.sql("INSERT INTO soumissionnaireblacklist (soumissionnaireId, blackListeMotiftId, soumissionnaireBlackListDateDebut) VALUES (3, 1, '2020-01-01')").update();
        gestionnaire(PUT, ao + "/fournisseurs", "{\"fournisseurs\":[1,3]}").andExpect(jsonPath("$.code").value("GMP-AO-015"));
        jdbc.sql("DELETE FROM soumissionnaireblacklist WHERE soumissionnaireId = 3").update();
        gestionnaire(PUT, ao + "/fournisseurs", "{\"fournisseurs\":[1,3,3]}").andExpect(jsonPath("$.length()").value(2));
        gestionnaire(PUT, ao + "/fournisseurs", "{\"fournisseurs\":[1]}").andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void chacunNeVoitQueSonPerimetre() throws Exception {
        int autre = JsonPath.read(corps(appeler(Roles.ADMIN, POST, BASE + "/dossiers-ppm/" + dossier(76), AO.formatted("AUTRE", 1, "2026-03-02"))
                .andExpect(status().isCreated())), "$.appelOffres.id");
        String filtre = "$[?(@.id == " + autre + ")]";
        for (String role : new String[] {Roles.GESTIONNAIRE_AO, Roles.LECTEUR, Roles.SUIVI, Roles.COMMISSION}) {
            appeler(role, GET, BASE, null).andExpect(status().isOk()).andExpect(jsonPath(filtre).isEmpty());
            for (String suite : new String[] {"", "/lots", "/fournisseurs", "/parametres", "/documents"}) {
                appeler(role, GET, BASE + "/" + autre + suite, null).andExpect(status().isNotFound());
            }
        }
        gestionnaire(POST, BASE + "/" + autre + "/publication", null).andExpect(status().isNotFound());
        appeler(Roles.ADMIN, GET, BASE, null).andExpect(jsonPath(filtre).isNotEmpty());
        appeler(Roles.LECTEUR, GET, BASE + "/dossiers-ppm", null).andExpect(status().isForbidden());

        // Un lot ne se lit pas à travers un autre appel d'offres.
        int mien = creer("MIEN", 1, dossier(75));
        int lot = JsonPath.read(corps(appeler(Roles.ADMIN, POST, BASE + "/" + autre + "/lots", LOT.formatted("L-AUTRE", 1))), "$[0].id");
        gestionnaire(GET, BASE + "/" + mien + "/lots/" + lot + "/phases", null).andExpect(status().isNotFound());
        gestionnaire(DELETE, BASE + "/" + mien, null).andExpect(status().isNoContent());
    }

    @Test
    void gereLesCahiersDesCharges() throws Exception {
        String cahiers = "/api/v1/cahiers-charges";
        gestionnaire(POST, cahiers, "{\"code\":\"X\",\"libelle\":\"X\",\"criteres\":[{\"critereId\":1,\"typeId\":3,\"eliminatoire\":false}]}")
                .andExpect(jsonPath("$.code").value("GMP-AO-017"));
        int id = cahier();
        appeler(Roles.LECTEUR, GET, cahiers + "/" + id, null).andExpect(jsonPath("$.criteres.length()").value(2))
                .andExpect(jsonPath("$.criteres[0].typeId").value(1)).andExpect(jsonPath("$.criteres[0].eliminatoire").value(true))
                .andExpect(jsonPath("$.criteres[1].noteBareme").value(40));
        gestionnaire(PUT, cahiers + "/" + id, "{\"code\":\"CC-M" + id + "\",\"libelle\":\"M\",\"criteres\":[{\"critereId\":1,\"typeId\":4,\"eliminatoire\":false}]}")
                .andExpect(jsonPath("$.criteres.length()").value(1));
        gestionnaire(DELETE, cahiers + "/" + id, null).andExpect(status().isNoContent());
        appeler(Roles.LECTEUR, DELETE, cahiers + "/" + id, null).andExpect(status().isForbidden());
    }

    @Test
    void deposeEtRelitUnDocument() throws Exception {
        String documents = BASE + "/" + creer("DOC", 1, dossier(75)) + "/documents";
        deposer(documents, "note.exe", "MZ").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("GMP-DOC-002"));
        deposer(documents, "vide.pdf", "").andExpect(jsonPath("$.code").value("GMP-DOC-001"));
        deposer(documents, "../règlement.pdf", "contenu-1").andExpect(status().isCreated());
        deposer(documents, "b.pdf", "contenu-2").andExpect(status().isCreated());
        String liste = corps(gestionnaire(GET, documents, null).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nomFichier").value("règlement.pdf")).andExpect(jsonPath("$[0].disponible").value(true)));
        int premier = JsonPath.read(liste, "$[0].id");
        int second = JsonPath.read(liste, "$[1].id");
        appeler(Roles.LECTEUR, GET, documents + "/" + premier + "/fichier", null).andExpect(status().isOk())
                .andExpect(content().string("contenu-1")).andExpect(header().string("Content-Type", "application/pdf"));
        gestionnaire(PUT, documents + "/ordre", "{\"documents\":[" + second + "," + premier + "]}").andExpect(status().isOk());
        gestionnaire(GET, documents, null).andExpect(jsonPath("$[0].id").value(second));
        gestionnaire(DELETE, documents + "/" + second, null).andExpect(status().isNoContent());
        gestionnaire(GET, documents + "/" + second + "/fichier", null).andExpect(status().isNotFound());
        assertThat(jdbc.sql("SELECT documentSupprime FROM document WHERE documentId = ?").param(second).query(Integer.class).single()).isZero();
        appeler(Roles.LECTEUR, DELETE, documents + "/" + premier, null).andExpect(status().isForbidden());
    }

    private ResultActions deposer(String chemin, String nom, String contenu) throws Exception {
        String compte = Roles.GESTIONNAIRE_AO.toLowerCase();
        return mvc.perform(multipart(chemin).file(new MockMultipartFile("fichier", nom, "application/x-inconnu", contenu.getBytes()))
                .param("nom", "Document")
                .with(jwt().jwt(j -> j.subject(compte).claim("preferred_username", compte))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + Roles.GESTIONNAIRE_AO))));
    }

    /** Nouveau dossier validé de cette autorité. */
    private int dossier(int autorite) {
        int id = 1000 + ++suite;
        jdbc.sql("""
                INSERT INTO gmp_dossier_ppm (id, code, reference, libelle, autorite_id, type_marche_id, etat_id, date_dossier)
                VALUES (:id, :code, 'R', 'L', :autorite, 1, 82, '2026-01-01')""")
                .param("id", id).param("code", "T" + id).param("autorite", autorite).update();
        return id;
    }

    private int creer(String code, int lots, int dossier) throws Exception {
        return JsonPath.read(corps(gestionnaire(POST, BASE + "/dossiers-ppm/" + dossier, AO.formatted(code, lots, "2026-03-02"))
                .andExpect(status().isCreated())), "$.appelOffres.id");
    }

    private int cahier() throws Exception {
        return JsonPath.read(corps(gestionnaire(POST, "/api/v1/cahiers-charges", "{\"code\":\"CC-" + ++suite + """
                ","libelle":"Cahier","criteres":[{"critereId":1,"typeId":1,"eliminatoire":true},
                {"critereId":2,"typeId":3,"eliminatoire":false,"noteBareme":40,"operateurId":1,"valeurLimite":3}]}""")
                .andExpect(status().isCreated())), "$.id");
    }

    private ResultActions gestionnaire(HttpMethod methode, String chemin, String corps) throws Exception {
        return appeler(Roles.GESTIONNAIRE_AO, methode, chemin, corps);
    }

    private static String corps(ResultActions resultat) throws Exception {
        return resultat.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }
}
