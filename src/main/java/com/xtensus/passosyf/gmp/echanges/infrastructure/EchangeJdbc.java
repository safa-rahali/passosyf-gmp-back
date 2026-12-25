package com.xtensus.passosyf.gmp.echanges.infrastructure;

import com.xtensus.passosyf.gmp.echanges.application.TypeEchange;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code correspondanceclarification}, {@code plainte} et leurs historiques. */
@Repository
@RequiredArgsConstructor
public class EchangeJdbc {

    private static final String CORRESPONDANCES = """
            SELECT c.correspondanceClrId AS id, c.appelOffreId AS appelOffresId, a.appelOffreCode AS appelOffres,
                   c.correspondanceclrObjet AS objet, c.correspondanceclrDescription AS description, c.correspondanceclrDate AS date,
                   NULL AS fournisseur, NULL AS categorie, c.correspondanceclrEtat AS etatId, e.etatLibelle AS etat
            FROM correspondanceclarification c LEFT JOIN appeloffres a ON a.appeloffresId = c.appelOffreId
            LEFT JOIN etat e ON e.etatId = c.correspondanceclrEtat
            WHERE c.correspondanceclrType = :type ORDER BY c.correspondanceClrId DESC""";

    private static final String PLAINTES = """
            SELECT p.plainteId AS id, p.plainteAoReference AS appelOffresId, a.appelOffreCode AS appelOffres, p.plainteObjet AS objet,
                   p.plainteDescription AS description, p.plainteDate AS date, s.soumissionnaireRaisonSociale AS fournisseur,
                   k.categoriePlainteLibelle AS categorie, p.etat AS etatId, e.etatLibelle AS etat
            FROM plainte p LEFT JOIN appeloffres a ON a.appeloffresId = p.plainteAoReference
            LEFT JOIN soumissionnaire s ON s.soumissionnaireReference = p.plainteSoumissionaireReference
            LEFT JOIN categorieplainte k ON k.categoriePlainteId = p.categoriePlainteId
            LEFT JOIN etat e ON e.etatId = p.etat
            ORDER BY p.plainteId DESC""";

    private final JdbcClient jdbc;

    public record Echange(int id, Integer appelOffresId, String appelOffres, String objet, String description, LocalDateTime date,
                          String fournisseur, String categorie, Integer etatId, String etat) {
    }

    /** @param reponse faux pour un message du fournisseur */
    public record Message(int id, String texte, boolean reponse, LocalDate date, String etat) {
    }

    public record Etat(int id, String libelle) {
    }

    public List<Echange> lister(TypeEchange type) {
        return type == TypeEchange.PLAINTE ? jdbc.sql(PLAINTES).query(Echange.class).list()
                : jdbc.sql(CORRESPONDANCES).param("type", type.name().toLowerCase()).query(Echange.class).list();
    }

    public List<Message> messages(TypeEchange type, int id) {
        return jdbc.sql((type == TypeEchange.PLAINTE ? """
                        SELECT h.historiquePlainteId AS id, h.historiquePlainteMessage AS texte, h.historiquePlainteOperation = 1 AS reponse,
                               h.historiquePlainteDate AS date, e.etatLibelle AS etat
                        FROM historiqueplainte h LEFT JOIN etat e ON e.etatId = h.etatId WHERE h.plainteId = :id ORDER BY 1"""
                        : """
                        SELECT h.correspondanceclrhisId AS id, h.correspondanceclrhisMessage AS texte,
                               h.correspondanceclrhisOperation = 1 AS reponse, h.correspondanceclrhisDate AS date, e.etatLibelle AS etat
                        FROM correspondanceclarificationhistorique h LEFT JOIN etat e ON e.etatId = h.etatId
                        WHERE h.correspondanceclrId = :id ORDER BY 1""")).param("id", id).query(Message.class).list();
    }

    public List<Etat> etats(TypeEchange type) {
        return jdbc.sql("""
                        SELECT etatId AS id, etatLibelle AS libelle FROM etat
                        WHERE etatcategorieId = :categorie AND etatId <> :initial ORDER BY etatOrdre, etatId""")
                .param("categorie", type.categorieEtat()).param("initial", type.etatInitial()).query(Etat.class).list();
    }

    /** @return identifiant de la réponse, auquel son document est joint */
    public int repondre(TypeEchange type, int id, int etatId, String message, LocalDate date) {
        boolean plainte = type == TypeEchange.PLAINTE;
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql(plainte ? """
                        INSERT INTO historiqueplainte (historiquePlainteMessage, historiquePlainteOperation, historiquePlainteDate, plainteId, etatId)
                        VALUES (:message, 1, :date, :id, :etat)"""
                        : """
                        INSERT INTO correspondanceclarificationhistorique (correspondanceclrhisMessage, correspondanceclrhisOperation,
                               correspondanceclrhisDate, correspondanceclrId, etatId)
                        VALUES (:message, 1, :date, :id, :etat)""")
                .param("message", message).param("date", date).param("id", id).param("etat", etatId).update(cle);
        jdbc.sql(plainte ? "UPDATE plainte SET etat = :etat WHERE plainteId = :id"
                        : "UPDATE correspondanceclarification SET correspondanceclrEtat = :etat WHERE correspondanceClrId = :id")
                .param("etat", etatId).param("id", id).update();
        return cle.getKey().intValue();
    }
}
