package com.xtensus.passosyf.gmp.parametrage.application;

/** Nettoyage des saisies : espaces de début et de fin retirés, texte vide enregistré comme absent. */
final class Textes {

    private Textes() {
    }

    static String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.strip();
    }
}
