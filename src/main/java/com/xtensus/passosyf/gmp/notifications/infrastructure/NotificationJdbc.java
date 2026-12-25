package com.xtensus.passosyf.gmp.notifications.infrastructure;

import com.xtensus.passosyf.gmp.notifications.domain.TypeNotification;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Modèles hérités ({@code notification}, {@code templatenotification}) et file d'envoi ({@code gmp_notification_envoi}). */
@Repository
@RequiredArgsConstructor
public class NotificationJdbc {

    private static final String MODELES = """
            SELECT n.notificationId AS id, n.notificationNomVariable AS code, COALESCE(n.notificationActivation, 0) AS active,
                   t.templateNotificationId AS modeleId, n.notificationLibelle AS objet, t.templateNotificationDescription AS message
            FROM notification n JOIN templatenotification t ON t.templateNotificationId = (
              SELECT MIN(x.templateNotificationId) FROM templatenotification x
              WHERE x.notificationId = n.notificationId AND COALESCE(x.templateNotificationSuppression, 0) = 0)
            WHERE COALESCE(n.notificationSuppression, 0) = 0 AND n.notificationNomVariable IN (:codes)
            """;

    private final JdbcClient jdbc;

    public record Modele(int id, String code, boolean active, int modeleId, String objet, String message) {

        public TypeNotification type() {
            return TypeNotification.de(code);
        }
    }

    /** E-mail à envoyer. */
    public record Courrier(int id, String destinataire, String objet, String message, int tentatives) {
    }

    public record Envoi(int id, String code, String destinataire, String adresse, String objet, LocalDateTime creeLe,
                        LocalDateTime envoyeLe, int tentatives, String erreur) {
    }

    public List<Modele> modeles() {
        return jdbc.sql(MODELES).param("codes", TypeNotification.codes()).query(Modele.class).list();
    }

    public Optional<Modele> modele(int id) {
        return jdbc.sql(MODELES + " AND n.notificationId = :id").param("codes", TypeNotification.codes()).param("id", id)
                .query(Modele.class).optional();
    }

    public void modifier(Modele modele, boolean active, String objet, String message) {
        jdbc.sql("UPDATE notification SET notificationActivation = :active, notificationLibelle = :objet WHERE notificationId = :id")
                .param("active", active).param("objet", objet).param("id", modele.id()).update();
        jdbc.sql("""
                        UPDATE templatenotification SET templateNotificationDescription = :message
                        WHERE templateNotificationId = :id""")
                .param("message", message).param("id", modele.modeleId()).update();
    }

    /** @param cle un e-mail déjà enregistré sous cette clé n'est pas enregistré de nouveau */
    public void enregistrer(int notificationId, String cle, int fournisseurId, String destinataire, String objet, String message,
                            LocalDateTime maintenant) {
        jdbc.sql("""
                        INSERT INTO gmp_notification_envoi (notification_id, cle, fournisseur_id, destinataire, objet, message, cree_le, prochain_essai)
                        VALUES (:notification, :cle, :fournisseur, :destinataire, :objet, :message, :maintenant, :maintenant)
                        ON DUPLICATE KEY UPDATE id = id""")
                .param("notification", notificationId).param("cle", cle).param("fournisseur", fournisseurId).param("destinataire", destinataire)
                .param("objet", objet).param("message", message).param("maintenant", maintenant).update();
    }

    /** Verrouille le prochain e-mail à envoyer. Un e-mail pris par une autre instance est ignoré. */
    public Optional<Courrier> prochain(LocalDateTime maintenant, int tentativesMax) {
        return jdbc.sql("""
                        SELECT id, destinataire, objet, message, tentatives FROM gmp_notification_envoi
                        WHERE envoye_le IS NULL AND prochain_essai <= :maintenant AND tentatives < :max
                        ORDER BY prochain_essai, id LIMIT 1 FOR UPDATE SKIP LOCKED""")
                .param("maintenant", maintenant).param("max", tentativesMax).query(Courrier.class).optional();
    }

    public void reserver(int id, LocalDateTime prochainEssai) {
        jdbc.sql("UPDATE gmp_notification_envoi SET tentatives = tentatives + 1, prochain_essai = :essai WHERE id = :id")
                .param("essai", prochainEssai).param("id", id).update();
    }

    public void envoye(int id, LocalDateTime maintenant) {
        jdbc.sql("UPDATE gmp_notification_envoi SET envoye_le = :maintenant, erreur = NULL WHERE id = :id")
                .param("maintenant", maintenant).param("id", id).update();
    }

    public void echec(int id, String erreur) {
        jdbc.sql("UPDATE gmp_notification_envoi SET erreur = :erreur WHERE id = :id").param("erreur", erreur).param("id", id).update();
    }

    public List<Envoi> derniers(int nombre) {
        return jdbc.sql("""
                        SELECT e.id, n.notificationNomVariable AS code, f.soumissionnaireRaisonSociale AS destinataire,
                               e.destinataire AS adresse, e.objet, e.cree_le AS creeLe, e.envoye_le AS envoyeLe, e.tentatives, e.erreur
                        FROM gmp_notification_envoi e JOIN notification n ON n.notificationId = e.notification_id
                        LEFT JOIN soumissionnaire f ON f.soumissionnaireReference = e.fournisseur_id
                        ORDER BY e.id DESC LIMIT :nombre""")
                .param("nombre", nombre).query(Envoi.class).list();
    }
}
