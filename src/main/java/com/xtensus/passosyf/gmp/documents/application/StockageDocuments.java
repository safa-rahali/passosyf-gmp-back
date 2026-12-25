package com.xtensus.passosyf.gmp.documents.application;

/** Port vers la GED. */
public interface StockageDocuments {

    /** @return identifiant du nœud créé */
    String deposer(String dossier, String nom, String typeMime, byte[] contenu);

    byte[] lire(String noeudId);
}
