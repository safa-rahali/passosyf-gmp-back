package com.xtensus.passosyf.gmp.echanges;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.xtensus.passosyf.gmp.ApiIT;
import com.xtensus.passosyf.gmp.notifications.application.Messagerie;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Lot 4 : clarifications, correspondances, plaintes et e-mails aux fournisseurs. */
class EchangesIT extends ApiIT {

    private static final String BASE = "/api/v1/echanges/";
    private static final String MODELES = "/api/v1/parametrage/notifications";

    @MockitoBean
    private JavaMailSender serveur;

    @Autowired
    private Messagerie messagerie;

    @BeforeEach
    void preparer() {
        jdbc.sql("DELETE FROM gmp_notification_envoi").update();
        jdbc.sql("INSERT IGNORE INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES (?, 75)")
                .param(Roles.GESTIONNAIRE_AO.toLowerCase()).update();
        when(serveur.createMimeMessage()).thenAnswer(_ -> new MimeMessage((Session) null));
    }

    @Test
    void repondreAUneClarificationJointLeDocumentEtPrevientLesInvites() throws Exception {
        int avant = documentsDeLAppelOffres();
        String fiche = repondre(Roles.GESTIONNAIRE_AO, "clarifications/1", 98, "Cinq centimètres.", "reponse.pdf").andExpect(status().isCreated())
                .andExpect(jsonPath("$.echange.etat").value("Traité")).andExpect(jsonPath("$.messages.length()").value(2))
                .andExpect(jsonPath("$.messages[0].message.reponse").value(false))
                .andExpect(jsonPath("$.messages[1].message.reponse").value(true))
                .andReturn().getResponse().getContentAsString();
        int message = JsonPath.read(fiche, "$.messages[1].message.id");
        int document = JsonPath.read(fiche, "$.messages[1].documents[0].id");
        appeler(Roles.GESTIONNAIRE_AO, GET, BASE + "clarifications/1/messages/" + message + "/documents/" + document + "/fichier", null)
                .andExpect(status().isOk()).andExpect(content().string("contenu"));
        assertThat(documentsDeLAppelOffres()).isEqualTo(avant + 1);
        assertThat(envois()).containsExactlyInAnyOrder("contact@alpha.exemple.test", "contact@beta.exemple.test");
        assertThat(jdbc.sql("SELECT MIN(message) FROM gmp_notification_envoi").query(String.class).single())
                .contains("AO-EX-900").contains("Organisme (exemple)").doesNotContain("#d");
    }

    @Test
    void plaintesEtCorrespondancesNEnvoientPasDEmail() throws Exception {
        repondre(Roles.ADMIN, "plaintes/1", 92, "Plainte recevable.", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.echange.etat").value("Recevable"))
                .andExpect(jsonPath("$.echange.fournisseur").value("Fournisseur Alpha (exemple)"));
        repondre(Roles.ADMIN, "correspondances/2", 97, "Oui.", null).andExpect(status().isCreated());
        repondre(Roles.ADMIN, "plaintes/1", 98, "X", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("GMP-ECHANGE-001"));
        repondre(Roles.ADMIN, "plaintes/1", 90, "X", null).andExpect(jsonPath("$.code").value("GMP-ECHANGE-001"));
        repondre(Roles.ADMIN, "plaintes/1", 92, " ", null).andExpect(jsonPath("$.code").value("GMP-VALID-400"));
        repondre(Roles.ADMIN, "plaintes/1", 95, "Clos.", null).andExpect(jsonPath("$.etats.length()").value(0));
        repondre(Roles.ADMIN, "plaintes/1", 92, "X", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GMP-ECHANGE-002"));
        jdbc.sql("UPDATE plainte SET etat = 90").update();
        assertThat(envois()).isEmpty();
    }

    @Test
    void unDocumentRefuseAnnuleLaReponse() throws Exception {
        int avant = messages();
        repondre(Roles.ADMIN, "correspondances/2", 99, "Voir le fichier.", "virus.exe").andExpect(jsonPath("$.code").value("GMP-DOC-002"));
        assertThat(messages()).isEqualTo(avant);
    }

    @Test
    void respecteLePerimetreEtLesRoles() throws Exception {
        appeler(Roles.SUIVI, GET, BASE + "plaintes", null).andExpect(status().isForbidden());
        repondre(Roles.LECTEUR, "plaintes/1", 92, "X", null).andExpect(status().isForbidden());
        jdbc.sql("DELETE FROM gmp_utilisateur_autorite WHERE identifiant = ?").param(Roles.GESTIONNAIRE_AO.toLowerCase()).update();
        appeler(Roles.GESTIONNAIRE_AO, GET, BASE + "plaintes", null).andExpect(jsonPath("$.length()").value(0));
        appeler(Roles.GESTIONNAIRE_AO, GET, BASE + "plaintes/1", null).andExpect(status().isNotFound());
        repondre(Roles.GESTIONNAIRE_AO, "plaintes/1", 92, "X", null).andExpect(status().isNotFound());
        appeler(Roles.ADMIN, GET, BASE + "inconnus", null).andExpect(status().isNotFound());
    }

    @Test
    void lAvisEtLeCompteSontNotifies() throws Exception {
        String ao = "/api/v1/appels-offres/900";
        appeler(Roles.ADMIN, PUT, ao + "/avis", "{\"avis\":\"Avis\"}").andExpect(status().isOk());
        // Les fournisseurs du type de marché du dossier, invités ou non ; d'autres tests peuvent en ajouter.
        assertThat(envois()).contains("contact@alpha.exemple.test", "contact@beta.exemple.test", "contact@gamma.exemple.test");
        assertThat(jdbc.sql("SELECT MIN(message) FROM gmp_notification_envoi").query(String.class).single())
                .contains("https://portail.exemple.test/index.php?id=102&amp;ao=900").contains("10/01/2027");
        jdbc.sql("DELETE FROM gmp_notification_envoi").update();
        appeler(Roles.ADMIN, PUT, "/api/v1/fournisseurs/2/compte", "{\"actif\":false}").andExpect(status().isOk());
        appeler(Roles.ADMIN, PUT, "/api/v1/fournisseurs/2/compte", "{\"actif\":true}").andExpect(status().isOk());
        assertThat(envois()).containsExactly("contact@beta.exemple.test", "contact@beta.exemple.test");
    }

    @Test
    void unModeleDesactiveNEnvoieRienEtUnEchecEstReessaye() throws Exception {
        appeler(Roles.GESTIONNAIRE_AO, GET, MODELES, null).andExpect(status().isForbidden());
        appeler(Roles.ADMIN, GET, MODELES, null).andExpect(jsonPath("$.serveur").value(true)).andExpect(jsonPath("$.notifications.length()").value(5));
        String modele = "{\"active\":%s,\"objet\":\"Clarification\",\"message\":\"Bonjour #d\"}";
        appeler(Roles.ADMIN, PUT, MODELES + "/3", modele.formatted(false)).andExpect(jsonPath("$.active").value(false));
        repondre(Roles.ADMIN, "clarifications/1", 97, "X", null).andExpect(status().isCreated());
        assertThat(envois()).isEmpty();

        appeler(Roles.ADMIN, PUT, MODELES + "/3", modele.formatted(true)).andExpect(status().isOk());
        repondre(Roles.ADMIN, "clarifications/1", 97, "X", null).andExpect(status().isCreated());
        doThrow(new MailSendException("arrêté")).when(serveur).send(any(MimeMessage.class));
        messagerie.envoyer();
        appeler(Roles.ADMIN, GET, MODELES + "/envois", null).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].etat").value("EN_ATTENTE"));
        org.mockito.Mockito.doNothing().when(serveur).send(any(MimeMessage.class));
        jdbc.sql("UPDATE gmp_notification_envoi SET prochain_essai = cree_le").update();
        messagerie.envoyer();
        messagerie.envoyer();
        verify(serveur, times(3)).send(any(MimeMessage.class));
        appeler(Roles.ADMIN, GET, MODELES + "/envois", null).andExpect(jsonPath("$[0].etat").value("ENVOYE"))
                .andExpect(jsonPath("$[1].etat").value("ENVOYE"));
    }

    private ResultActions repondre(String role, String echange, int etat, String message, String fichier) throws Exception {
        MockMultipartHttpServletRequestBuilder requete = multipart(BASE + echange + "/reponses");
        if (fichier != null) {
            requete.file(new MockMultipartFile("fichier", fichier, null, "contenu".getBytes()));
        }
        String compte = role.toLowerCase();
        return mvc.perform(requete.param("etatId", String.valueOf(etat)).param("message", message)
                .with(jwt().jwt(j -> j.subject(compte).claim("preferred_username", compte))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private List<String> envois() {
        return jdbc.sql("SELECT destinataire FROM gmp_notification_envoi").query(String.class).list();
    }

    private int messages() {
        return jdbc.sql("SELECT COUNT(*) FROM correspondanceclarificationhistorique").query(Integer.class).single();
    }

    private int documentsDeLAppelOffres() {
        return jdbc.sql("SELECT COUNT(*) FROM document WHERE documentAppelOffreId = 900 AND documentNom = 'Clarification'")
                .query(Integer.class).single();
    }
}
