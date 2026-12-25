package com.xtensus.passosyf.gmp.notifications.application;

import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc.Courrier;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Envoi des e-mails enregistrés. Chaque e-mail est réservé avant l'envoi : une autre instance ne le prend pas,
 * et un échec est réessayé plus tard, cinq fois au plus.
 */
@Slf4j
@Component
public class Messagerie {

    static final int TENTATIVES_MAX = 5;
    private static final int PAR_PASSAGE = 100;
    private static final Duration NOUVEL_ESSAI = Duration.ofMinutes(5);

    private final NotificationJdbc notifications;
    private final JavaMailSender serveur;
    private final Horloge horloge;
    private final TransactionTemplate transaction;
    private final String expediteur;
    private final boolean configuree;

    Messagerie(NotificationJdbc notifications, JavaMailSender serveur, Horloge horloge, TransactionTemplate transaction,
               @Value("${spring.mail.host:}") String hote, @Value("${gmp.notifications.expediteur:}") String expediteur) {
        this.notifications = notifications;
        this.serveur = serveur;
        this.horloge = horloge;
        this.transaction = transaction;
        this.expediteur = expediteur.strip();
        this.configuree = !hote.isBlank() && !this.expediteur.isEmpty();
    }

    /** Un serveur d'envoi et une adresse d'expéditeur sont renseignés. */
    public boolean configuree() {
        return configuree;
    }

    @Scheduled(initialDelayString = "${gmp.notifications.envoi:30s}", fixedDelayString = "${gmp.notifications.envoi:30s}")
    public void envoyer() {
        if (!configuree) {
            return;
        }
        for (int i = 0; i < PAR_PASSAGE; i++) {
            Optional<Courrier> courrier = reserver();
            if (courrier.isEmpty() || !envoyer(courrier.get())) {
                return;
            }
        }
    }

    private Optional<Courrier> reserver() {
        return transaction.execute(_ -> {
            Optional<Courrier> courrier = notifications.prochain(horloge.maintenant(), TENTATIVES_MAX);
            courrier.ifPresent(c -> notifications.reserver(c.id(),
                    horloge.maintenant().plus(NOUVEL_ESSAI.multipliedBy(1L << 2 * c.tentatives()))));
            return courrier;
        });
    }

    /** @return faux si l'envoi a échoué : les suivants attendent le prochain passage */
    private boolean envoyer(Courrier courrier) {
        try {
            MimeMessage message = serveur.createMimeMessage();
            MimeMessageHelper contenu = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            contenu.setFrom(expediteur);
            contenu.setTo(courrier.destinataire());
            contenu.setSubject(courrier.objet());
            contenu.setText(courrier.message(), true);
            serveur.send(message);
            notifications.envoye(courrier.id(), horloge.maintenant());
            return true;
        } catch (MessagingException e) {
            log.warn("Notification {} : adresse invalide", courrier.id(), e);
            notifications.echec(courrier.id(), "Adresse invalide.");
            return true;
        } catch (MailAuthenticationException e) {
            log.error("Notification {} : connexion refusée par le serveur d'envoi", courrier.id(), e);
            notifications.echec(courrier.id(), "Le serveur d'envoi refuse la connexion.");
            return false;
        } catch (MailException e) {
            log.warn("Notification {} : envoi impossible", courrier.id(), e);
            notifications.echec(courrier.id(), "Serveur d'envoi injoignable, ou e-mail refusé.");
            return false;
        }
    }
}
