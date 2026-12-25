package com.xtensus.passosyf.gmp.documents.application;

import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.documents.infrastructure.ConfigurationGed;
import com.xtensus.passosyf.gmp.documents.infrastructure.DocumentJdbc;
import com.xtensus.passosyf.gmp.documents.infrastructure.DocumentJdbc.Emplacement;
import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class DocumentService implements Documents {

    private static final int LONGUEUR_NOM_FICHIER = 200;

    private final DocumentJdbc documents;
    private final StockageDocuments stockage;
    private final ConfigurationGed config;
    private final Journal journal;
    private final Horloge horloge;

    @Override
    public List<DocumentJoint> lister(Rattachement rattachement) {
        return documents.lister(rattachement);
    }

    /** La ligne et le fichier vont ensemble : un dépôt refusé par Alfresco annule l'enregistrement. */
    @Override
    @Transactional
    public void deposer(Rattachement rattachement, Depot depot) {
        String nomFichier = nomSur(depot.nomFichier());
        String extension = nomFichier.substring(nomFichier.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (depot.contenu().length == 0) {
            throw erreur("GMP-DOC-001", "Le fichier est vide.", HttpStatus.BAD_REQUEST);
        }
        if (!nomFichier.contains(".") || !config.extensions().contains(extension)) {
            throw erreur("GMP-DOC-002", "Type de fichier refusé. Types acceptés : "
                    + String.join(", ", config.extensions().stream().sorted().toList()) + ".", HttpStatus.BAD_REQUEST);
        }
        int numero = documents.nombreDepots(rattachement) + 1;
        String reference = "%d.DOC.%03d".formatted(rattachement.id(), numero);
        int id = documents.creer(rattachement, depot, reference, extension, documents.lister(rattachement).size() + 1,
                horloge.aujourdhui());
        // Le type vient de l'extension : celui qu'annonce le navigateur n'est pas fiable.
        String typeMime = MediaTypeFactory.getMediaType(nomFichier).orElse(MediaType.APPLICATION_OCTET_STREAM).toString();
        String noeud = stockage.deposer("%s%05d".formatted(rattachement.type().dossier(), rattachement.id()),
                "Doc%05d_%s".formatted(id, nomFichier), typeMime, depot.contenu());
        documents.enregistrerEmplacement(id, new Emplacement(noeud, nomFichier, typeMime), depot.contenu().length);
        journal.tracer(ActionJournal.AJOUT, "Document " + reference + " : " + depot.nom());
    }

    @Override
    public Fichier lire(Rattachement rattachement, int documentId) {
        trouver(rattachement, documentId);
        Emplacement e = documents.emplacement(documentId).orElseThrow(() -> erreur("GMP-DOC-003",
                "Ce document est dans l'ancienne gestion documentaire : il n'est pas encore accessible ici.", HttpStatus.CONFLICT));
        return new Fichier(e.nomFichier(), e.typeMime(), stockage.lire(e.noeudId()));
    }

    @Override
    @Transactional
    public void retirer(Rattachement rattachement, int documentId) {
        DocumentJoint document = trouver(rattachement, documentId);
        documents.retirer(documentId, horloge.aujourdhui());
        journal.tracer(ActionJournal.SUPPRESSION, "Document " + document.reference() + " : " + document.nom());
    }

    @Override
    @Transactional
    public void ordonner(Rattachement rattachement, List<Integer> documentIds) {
        List<Integer> existants = documents.lister(rattachement).stream().map(DocumentJoint::id).toList();
        if (documentIds.size() != existants.size() || !new HashSet<>(existants).equals(new HashSet<>(documentIds))) {
            throw erreur("GMP-DOC-004", "La liste des documents a changé : rechargez la page.", HttpStatus.CONFLICT);
        }
        for (int i = 0; i < documentIds.size(); i++) {
            documents.ordonner(documentIds.get(i), i + 1);
        }
    }

    private DocumentJoint trouver(Rattachement rattachement, int documentId) {
        return documents.lister(rattachement).stream().filter(d -> d.id() == documentId).findFirst()
                .orElseThrow(() -> erreur("GMP-DOC-404", "Document introuvable.", HttpStatus.NOT_FOUND));
    }

    /** Sans chemin ni caractère refusé par Alfresco. */
    private static String nomSur(String nom) {
        String sansChemin = nom == null ? "" : nom.substring(Math.max(nom.lastIndexOf('/'), nom.lastIndexOf('\\')) + 1);
        String propre = sansChemin.replaceAll("[\\p{Cntrl}\"*<>?|:]", "_").strip();
        return propre.length() <= LONGUEUR_NOM_FICHIER ? propre : propre.substring(propre.length() - LONGUEUR_NOM_FICHIER);
    }

    private static BusinessException erreur(String code, String message, HttpStatus statut) {
        return new BusinessException(code, message, statut);
    }
}
