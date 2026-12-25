package com.xtensus.passosyf.gmp.depouillement;

import java.util.List;

/** Dossiers des fournisseurs, vus des autres modules. */
public interface Candidatures {

    /** Libellés des pièces à réclamer. Réservé à la commission, pendant l'examen administratif, sur un dossier incomplet. */
    List<String> piecesARelancer(int appelOffresId, int fournisseurId);

    /** Fournisseurs différents ayant soumissionné aux appels d'offres du périmètre de l'utilisateur connecté. */
    int fournisseursAyantSoumissionne();
}
