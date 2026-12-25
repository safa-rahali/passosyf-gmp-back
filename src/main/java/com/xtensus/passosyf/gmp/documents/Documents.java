package com.xtensus.passosyf.gmp.documents;

import java.time.LocalDate;
import java.util.List;

/**
 * Documents joints à un élément d'un autre module. Le module appelant vérifie d'abord que
 * l'utilisateur a accès à cet élément.
 */
public interface Documents {

    /** @param disponible faux pour un document resté dans l'ancienne arborescence d'Alfresco (Q32) */
    record DocumentJoint(int id, String reference, String nom, String objet, String commentaire, LocalDate date,
                         Integer ordre, String nomFichier, Long taille, boolean disponible) {
    }

    record Depot(String nom, String objet, String commentaire, String nomFichier, byte[] contenu) {
    }

    record Fichier(String nom, String typeMime, byte[] contenu) {
    }

    List<DocumentJoint> lister(Rattachement rattachement);

    void deposer(Rattachement rattachement, Depot depot);

    Fichier lire(Rattachement rattachement, int documentId);

    /** Le document n'est plus affiché ; le fichier reste dans Alfresco. */
    void retirer(Rattachement rattachement, int documentId);

    /** @param documentIds tous les documents de l'élément, dans le nouvel ordre */
    void ordonner(Rattachement rattachement, List<Integer> documentIds);
}
