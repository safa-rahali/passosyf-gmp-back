package com.xtensus.passosyf.gmp.notifications.application;

import com.xtensus.passosyf.gmp.notifications.domain.TypeNotification;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc.Envoi;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc.Modele;
import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Modèles d'e-mails et historique des envois. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private static final int DERNIERS = 100;

    private final NotificationJdbc notifications;
    private final Messagerie messagerie;
    private final Journal journal;

    /** @param serveur un serveur d'envoi est configuré */
    public record Vue(boolean serveur, List<Modele> modeles) {
    }

    public Vue lister() {
        List<Modele> modeles = notifications.modeles().stream().sorted(Comparator.comparing(Modele::type)).toList();
        return new Vue(messagerie.configuree(), modeles);
    }

    @Transactional
    public Modele modifier(int id, boolean active, String objet, String message) {
        Modele modele = trouver(id);
        notifications.modifier(modele, active, objet.strip(), message.strip());
        TypeNotification type = modele.type();
        journal.tracer(ActionJournal.MODIFICATION, "Notification : " + type.getLibelle());
        return trouver(id);
    }

    public List<Envoi> derniersEnvois() {
        return notifications.derniers(DERNIERS);
    }

    public static boolean enEchec(Envoi envoi) {
        return envoi.envoyeLe() == null && envoi.tentatives() >= Messagerie.TENTATIVES_MAX;
    }

    private Modele trouver(int id) {
        return notifications.modele(id)
                .orElseThrow(() -> new BusinessException("GMP-NOTIF-404", "Notification introuvable.", HttpStatus.NOT_FOUND));
    }
}
