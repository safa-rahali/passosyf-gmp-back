package com.xtensus.passosyf.gmp.notifications.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelOffresAnnule;
import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.AvisPublie;
import com.xtensus.passosyf.gmp.contrats.AttributionAnnoncee;
import com.xtensus.passosyf.gmp.echanges.ClarificationRepondue;
import com.xtensus.passosyf.gmp.fournisseurs.CompteFournisseurChange;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.lettres.RelanceEmise;
import com.xtensus.passosyf.gmp.notifications.domain.Gabarit;
import com.xtensus.passosyf.gmp.notifications.domain.TypeNotification;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Prépare les e-mails aux fournisseurs. Ils sont enregistrés dans la transaction de l'action, puis
 * envoyés par {@link Messagerie} : une action annulée n'envoie rien, et un serveur d'envoi arrêté ne
 * bloque personne. L'ancienne application envoyait pendant l'action, à tous les destinataires ensemble.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Notificateur {

    /** Nom de l'organisme repris de l'ancienne application, à défaut l'en-tête des documents. */
    private static final List<String> PARAMETRES_ORGANISME = List.of("comores_rcip", "Nom_Societe");
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter INSTANT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NotificationJdbc notifications;
    private final Messagerie messagerie;
    private final AppelsOffres appelsOffres;
    private final Fournisseurs fournisseurs;
    private final Parametres parametres;
    private final Horloge horloge;

    @EventListener
    void surAvis(AvisPublie e) {
        proteger(() -> appelsOffres.trouver(e.appelOffresId()).filter(ao -> ao.typeMarcheId() != null).ifPresent(ao -> {
            String portail = parametres.texte("lien_Portail").orElse("");
            Map<String, String> valeurs = valeurs(ao);
            valeurs.put("#c", ao.dateLimiteRemise() == null ? "" : JOUR.format(ao.dateLimiteRemise()));
            valeurs.put("#r", portail);
            valeurs.put("#v", portail.isEmpty() ? "" : portail + "/index.php?id=102&ao=" + ao.id());
            notifier(TypeNotification.AVIS, ao.id() + ":" + horloge.maintenant(), fournisseurs.parTypeMarche(ao.typeMarcheId()), valeurs);
        }));
    }

    @EventListener
    void surAnnulation(AppelOffresAnnule e) {
        proteger(() -> appelsOffres.trouver(e.appelOffresId()).ifPresent(ao ->
                notifier(TypeNotification.ANNULATION, ao.id(), invites(ao.id()), valeurs(ao))));
    }

    @EventListener
    void surClarification(ClarificationRepondue e) {
        proteger(() -> appelsOffres.trouver(e.appelOffresId()).ifPresent(ao ->
                notifier(TypeNotification.CLARIFICATION, e.reponseId(), invites(ao.id()), valeurs(ao))));
    }

    /** Pour ces deux e-mails, #p est l'intitulé de l'appel d'offres, et non l'organisme. */
    @EventListener
    void surAttribution(AttributionAnnoncee e) {
        proteger(() -> appelsOffres.trouver(e.appelOffresId()).ifPresent(ao -> {
            Map<String, String> valeurs = new HashMap<>(Map.of("#p", ao.intitule(), "#n", e.code(), "#d", ao.code()));
            notifier(TypeNotification.ATTRIBUTION, e.marcheId(), fournisseurs.resumes(List.of(e.titulaireId())), valeurs);
            notifier(TypeNotification.NON_ATTRIBUTION, ao.id(), fournisseurs.resumes(e.nonRetenus()), valeurs);
        }));
    }

    @EventListener
    void surRelance(RelanceEmise e) {
        proteger(() -> appelsOffres.trouver(e.appelOffresId()).ifPresent(ao -> {
            Map<String, String> valeurs = valeurs(ao);
            valeurs.put("#c", String.join(", ", e.pieces()));
            valeurs.put("#h", String.valueOf(e.delaiHeures()));
            notifier(TypeNotification.RELANCE, e.lettreId(), fournisseurs.resumes(List.of(e.fournisseurId())), valeurs);
        }));
    }

    @EventListener
    void surCompte(CompteFournisseurChange e) {
        String instant = INSTANT.format(horloge.maintenant());
        proteger(() -> notifier(e.actif() ? TypeNotification.COMPTE_ACTIVE : TypeNotification.COMPTE_DESACTIVE, horloge.maintenant(),
                fournisseurs.resumes(List.of(e.fournisseurId())), new HashMap<>(Map.of("#d", instant))));
    }

    private List<Fournisseurs.Resume> invites(int appelOffresId) {
        return fournisseurs.resumes(appelsOffres.fournisseursInvites(appelOffresId));
    }

    private static Map<String, String> valeurs(AppelsOffres.Resume ao) {
        return new HashMap<>(Map.of("#d", ao.code(), "#n", ao.objet()));
    }

    /** @param objet ce que l'e-mail concerne ; un avis corrigé est renvoyé, comme avant */
    private void notifier(TypeNotification type, Object objet, List<Fournisseurs.Resume> destinataires, Map<String, String> valeurs) {
        if (!messagerie.configuree()) {
            return;
        }
        String organisme = PARAMETRES_ORGANISME.stream().flatMap(p -> parametres.texte(p).stream()).findFirst().orElse("");
        valeurs.putIfAbsent("#p", organisme);
        valeurs.put("#I", organisme);
        notifications.modeles().stream().filter(m -> m.type() == type && m.active()).findFirst().ifPresent(modele ->
                destinataires.stream().filter(f -> f.email() != null && !f.email().isBlank()).forEach(f ->
                        notifications.enregistrer(modele.id(), "%s:%s:%d".formatted(type.name(), objet, f.id()), f.id(), f.email().strip(),
                                Gabarit.objet(modele.objet(), valeurs), Gabarit.html(modele.message(), valeurs), horloge.maintenant())));
    }

    /** Une notification en erreur ne bloque pas l'action. */
    private static void proteger(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.error("Notification impossible", e);
        }
    }
}
