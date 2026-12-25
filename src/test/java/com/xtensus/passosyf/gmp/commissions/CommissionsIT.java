package com.xtensus.passosyf.gmp.commissions;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import org.junit.jupiter.api.Test;

/** Lot 2 : commissions, composition et périmètre. */
class CommissionsIT extends ApiIT {

    private static final String BASE = "/api/v1/commissions";

    @Test
    void exigeDeuxMembresEtLEffectifPrevu() throws Exception {
        appeler(Roles.GESTIONNAIRE_AO, POST, BASE, "{\"intitule\":\"A\",\"objet\":\"B\",\"nombreMembres\":1}")
                .andExpect(status().isBadRequest());
        String chemin = BASE + "/" + creer(3);
        composer(chemin, 101, "[102]").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("GMP-COMMISSION-001"));
        composer(chemin, 101, "[101,102]").andExpect(status().isUnprocessableContent());
        composer(chemin, 101, "[102,999]").andExpect(status().isNotFound());
        composer(chemin, 101, "[102,103]").andExpect(status().isOk())
                .andExpect(jsonPath("$.commission.complete").value(true)).andExpect(jsonPath("$.president.id").value(101))
                .andExpect(jsonPath("$.membres.length()").value(2));
        appeler(Roles.GESTIONNAIRE_AO, DELETE, chemin, null).andExpect(status().isNoContent());
    }

    @Test
    void neChangePasUneCommissionAffectee() throws Exception {
        int id = creer(2);
        jdbc.sql("INSERT INTO appeloffres (appeloffresId, modeReglementId, etatId, natureId, appelOffreCode) VALUES (99000, 1, 1, 1, 'AO-99000')").update();
        jdbc.sql("INSERT INTO commissionappeloffre (commissionReference, appelOffreReference) VALUES (?, 99000)").param(id).update();
        composer(BASE + "/" + id, 101, "[102]").andExpect(status().isConflict());
        appeler(Roles.GESTIONNAIRE_AO, DELETE, BASE + "/" + id, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-COMMISSION-002"));
    }

    /** Le compte de test « gmp_commission » est rattaché à une personne qui ne siège que dans une commission. */
    @Test
    void unMembreNeVoitQueSesCommissions() throws Exception {
        appeler(Roles.ADMIN, POST, "/api/v1/personnes",
                "{\"matricule\":200,\"nom\":\"T\",\"prenom\":\"T\",\"identifiant\":\"" + Roles.COMMISSION.toLowerCase() + "\"}")
                .andExpect(status().isCreated());
        appeler(Roles.COMMISSION, GET, BASE, null).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        int id = creer(2);
        composer(BASE + "/" + id, 101, "[200]").andExpect(status().isOk());
        appeler(Roles.COMMISSION, GET, BASE, null).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
        appeler(Roles.COMMISSION, GET, BASE + "/" + id, null).andExpect(status().isOk());
        appeler(Roles.COMMISSION, GET, BASE + "/1", null).andExpect(status().isNotFound());
        appeler(Roles.COMMISSION, DELETE, BASE + "/" + id, null).andExpect(status().isForbidden());
        appeler(Roles.FINANCIER, GET, BASE, null).andExpect(status().isForbidden());
    }

    @Test
    void protegeLesPersonnes() throws Exception {
        String personnes = "/api/v1/personnes";
        appeler(Roles.ADMIN, POST, personnes, "{\"matricule\":101,\"nom\":\"X\",\"prenom\":\"X\"}")
                .andExpect(jsonPath("$.code").value("GMP-COMMISSION-003"));
        appeler(Roles.ADMIN, PUT, personnes + "/102", "{\"nom\":\"X\",\"prenom\":\"X\",\"identifiant\":\"COMMISSION.gmp\"}")
                .andExpect(jsonPath("$.code").value("GMP-COMMISSION-004"));
        appeler(Roles.ADMIN, DELETE, personnes + "/101", null).andExpect(jsonPath("$.code").value("GMP-COMMISSION-005"));
        appeler(Roles.GESTIONNAIRE_AO, GET, personnes, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].motDePasse").doesNotExist());
        appeler(Roles.GESTIONNAIRE_AO, PUT, personnes + "/102", "{\"nom\":\"X\",\"prenom\":\"X\"}").andExpect(status().isForbidden());
    }

    private int creer(int membres) throws Exception {
        return JsonPath.read(appeler(Roles.GESTIONNAIRE_AO, POST, BASE,
                "{\"intitule\":\"Essai\",\"objet\":\"Objet\",\"nombreMembres\":" + membres + "}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.commission.id");
    }

    private org.springframework.test.web.servlet.ResultActions composer(String chemin, int president, String membres) throws Exception {
        return appeler(Roles.GESTIONNAIRE_AO, PUT, chemin + "/composition",
                "{\"presidentId\":" + president + ",\"membres\":" + membres + "}");
    }
}
