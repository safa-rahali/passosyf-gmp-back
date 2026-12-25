package com.xtensus.passosyf.gmp.shared.journal;

import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Journal des actions dans la table héritée {@code trace}, au format de l'ancienne application :
 * {@code [jj/mm/aaaa hh:mm:ss] [INFO] [utilisateur] [événement] [objet]}. L'écriture se fait dans la
 * transaction de l'action : une action annulée ne laisse pas de trace. Une erreur du journal est
 * consignée dans les journaux du serveur, sans bloquer l'action.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Journal {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final int LONGUEUR_TEXTE = 1000;
    private static final int LONGUEUR_NOM = 254;

    private final JdbcClient jdbc;
    private final Horloge horloge;
    private final UtilisateurCourant utilisateur;

    /** @param objet élément concerné, par exemple « Mode de Passation : Appel d'offres restreint » */
    public void tracer(ActionJournal action, String objet) {
        String nom = tronquer(utilisateur.nomComplet(), LONGUEUR_NOM);
        String date = FORMAT.format(horloge.maintenant());
        try {
            var modele = jdbc.sql("""
                            SELECT l.logId AS id, e.evenementLibelle AS evenement
                            FROM xtelog l LEFT JOIN evenement e ON e.evenementId = l.evenementId
                            WHERE l.logLibelle = :action ORDER BY l.logId LIMIT 1""")
                    .param("action", action.getLibelle()).query(LogHerite.class).optional();
            String evenement = modele.map(LogHerite::evenement).orElse(action.getLibelle());
            String texte = "[%s] [INFO] [%s] [%s] [%s]".formatted(date, nom, evenement, objet);
            jdbc.sql("""
                            INSERT INTO trace (userTexte, dateTexte, traceTexte, typelog, logId)
                            VALUES (:nom, :date, :texte, 'INFO', :log)""")
                    .param("nom", nom).param("date", date).param("texte", tronquer(texte, LONGUEUR_TEXTE))
                    .param("log", modele.map(LogHerite::id).orElse(null)).update();
        } catch (RuntimeException e) {
            log.error("Écriture du journal impossible : {} {}", action, objet, e);
        }
    }

    record LogHerite(Integer id, String evenement) {
    }

    private static String tronquer(String texte, int longueur) {
        return texte.length() <= longueur ? texte : texte.substring(0, longueur);
    }
}
