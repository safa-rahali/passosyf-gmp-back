package com.xtensus.passosyf.gmp.pilotage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ContratIT;
import com.xtensus.passosyf.gmp.PdfDeTest;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Lot 10 : tableau de bord et fiche d'appel d'offres. */
class PilotageIT extends ContratIT {

    private static final String BASE = "/api/v1/pilotage";

    @Test
    void chacunVoitSonPerimetre() throws Exception {
        String admin = appeler(Roles.ADMIN, GET, BASE, null).andExpect(jsonPath("$.contrats.total").value(1))
                .andExpect(jsonPath("$.contrats.etats[0].nombre").value(1)).andReturn().getResponse().getContentAsString();
        int total = JsonPath.read(admin, "$.appelsOffres.total");
        assertThat(total).isEqualTo(jdbc.sql("SELECT COUNT(*) FROM appeloffres").query(Integer.class).single());
        assertThat(JsonPath.<java.util.List<Integer>>read(admin, "$.appelsOffres.etats[*].nombre").stream().mapToInt(n -> n).sum()).isEqualTo(total);
        appeler(Roles.SUIVI, GET, BASE, null).andExpect(jsonPath("$.references").value(nullValue()))
                .andExpect(jsonPath("$.contrats.total").value(1));
        // Sans commission ni autorité, rien n'est compté.
        appeler(Roles.COMMISSION, GET, BASE, null).andExpect(jsonPath("$.appelsOffres.total").value(0))
                .andExpect(jsonPath("$.contrats").value(nullValue()));
    }

    @Test
    void unContratResilieNEstPlusDansLeMontant() throws Exception {
        jdbc.sql("UPDATE marche SET etatId = 28 WHERE marcheReference = ?").param(marche).update();
        appeler(Roles.ADMIN, GET, BASE, null).andExpect(jsonPath("$.contrats.total").value(1)).andExpect(jsonPath("$.contrats.montantTtc").value(0));
    }

    @Test
    void lesProchainesEcheancesSontTriees() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(2);
        jdbc.sql("UPDATE appeloffres SET appelOffreDateLimiteRemise = :a, appelOffreDateSeanceOuverturePlis = :b WHERE appeloffresId = 902")
                .param("a", demain).param("b", demain.plusDays(1)).update();
        try {
            appeler(Roles.ADMIN, GET, BASE, null).andExpect(jsonPath("$.echeances[0].nature").value("Remise des offres"))
                    .andExpect(jsonPath("$.echeances[0].appelOffresId").value(902));
        } finally {
            jdbc.sql("UPDATE appeloffres SET appelOffreDateLimiteRemise = NULL, appelOffreDateSeanceOuverturePlis = NULL WHERE appeloffresId = 902")
                    .update();
        }
    }

    @Test
    void laFicheDUnAppelDOffresListeSesLotsEtSesPhases() throws Exception {
        assertThat(PdfDeTest.texte(appeler(Roles.LECTEUR, GET, "/api/v1/appels-offres/902/pdf", null).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsByteArray())).contains("Fiche d'appel d'offres", "LOT-EX-11", "Phases du lot LOT-EX-12");
        appeler(Roles.COMMISSION, GET, "/api/v1/appels-offres/902/pdf", null).andExpect(status().isNotFound());
    }
}
