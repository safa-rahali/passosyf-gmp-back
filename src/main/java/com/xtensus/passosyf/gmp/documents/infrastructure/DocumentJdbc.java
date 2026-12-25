package com.xtensus.passosyf.gmp.documents.infrastructure;

import com.xtensus.passosyf.gmp.documents.Documents.Depot;
import com.xtensus.passosyf.gmp.documents.Documents.DocumentJoint;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Table héritée {@code document}. Attention à {@code documentSupprime} : malgré son nom, l'ancienne
 * application y écrit 1 pour un document visible.
 */
@Repository
@RequiredArgsConstructor
public class DocumentJdbc {

    private final JdbcClient jdbc;

    public record Emplacement(String noeudId, String nomFichier, String typeMime) {
    }

    public List<DocumentJoint> lister(Rattachement r) {
        return jdbc.sql("""
                        SELECT d.documentId AS id, d.documentReference AS reference, d.documentNom AS nom, d.documentObjet AS objet,
                               d.documentCommentaire AS commentaire, d.documentDateInsertion AS date, d.documentOrdre AS ordre,
                               g.nom_fichier AS nomFichier, g.taille AS taille, g.document_id IS NOT NULL AS disponible
                        FROM document d LEFT JOIN gmp_document_ged g ON g.document_id = d.documentId
                        WHERE d.documentSupprime = 1 AND %s
                        ORDER BY d.documentOrdre IS NULL, d.documentOrdre, d.documentId""".formatted(filtre(r)))
                .param("id", r.id()).query(DocumentJoint.class).list();
    }

    /** Nombre de documents déposés, retirés compris : les références ne sont jamais réutilisées. */
    public int nombreDepots(Rattachement r) {
        return jdbc.sql("SELECT COUNT(*) FROM document d WHERE " + filtre(r)).param("id", r.id())
                .query(Integer.class).single();
    }

    public int creer(Rattachement r, Depot d, String reference, String extension, int ordre, LocalDate date) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        boolean colonne = r.type().colonne() != null;
        jdbc.sql("""
                        INSERT INTO document (documentReference, documentNom, documentObjet, documentCommentaire, documentType,
                                              documentDateInsertion, documentSupprime, documentOrdre, documentCategorieId%s)
                        VALUES (:reference, :nom, :objet, :commentaire, :extension, :date, 1, :ordre, :categorie%s)"""
                        .formatted(colonne ? ", " + r.type().colonne() : "", colonne ? ", :id" : ""))
                .param("reference", reference).param("nom", d.nom()).param("objet", d.objet()).param("commentaire", d.commentaire())
                .param("extension", "." + extension).param("date", date).param("ordre", ordre)
                .param("categorie", r.type().categorieId()).param("id", r.id()).update(cle);
        int documentId = cle.getKey().intValue();
        if (!colonne) {
            jdbc.sql("INSERT INTO gmp_document_lien (document_id, type, element_id) VALUES (:document, :type, :id)")
                    .param("document", documentId).param("type", r.type().name()).param("id", r.id()).update();
        }
        return documentId;
    }

    private static String filtre(Rattachement r) {
        return r.type().colonne() != null ? "d." + r.type().colonne() + " = :id"
                : "EXISTS (SELECT 1 FROM gmp_document_lien l WHERE l.document_id = d.documentId AND l.type = '" + r.type().name()
                        + "' AND l.element_id = :id)";
    }

    public void enregistrerEmplacement(int documentId, Emplacement e, long taille) {
        jdbc.sql("INSERT INTO gmp_document_ged (document_id, noeud_id, nom_fichier, type_mime, taille) VALUES (:id, :noeud, :nom, :mime, :taille)")
                .param("id", documentId).param("noeud", e.noeudId()).param("nom", e.nomFichier()).param("mime", e.typeMime())
                .param("taille", taille).update();
    }

    public Optional<Emplacement> emplacement(int documentId) {
        return jdbc.sql("SELECT noeud_id, nom_fichier, type_mime FROM gmp_document_ged WHERE document_id = :id")
                .param("id", documentId).query(Emplacement.class).optional();
    }

    public void retirer(int documentId, LocalDate date) {
        jdbc.sql("UPDATE document SET documentSupprime = 0, documentSupprimeDate = :date WHERE documentId = :id")
                .param("date", date).param("id", documentId).update();
    }

    public void ordonner(int documentId, int ordre) {
        jdbc.sql("UPDATE document SET documentOrdre = :ordre WHERE documentId = :id").param("ordre", ordre)
                .param("id", documentId).update();
    }
}
