package com.xtensus.passosyf.gmp.parametrage;

/** Catégories d'états héritées ({@code etat.etatcategorieId}), relevées dans l'ancien code. */
public enum CategorieEtat {
    APPEL_OFFRES(1), LOT(2), PHASE(3), MARCHE(4), AVANCE(6), CAUTION(8), COMMISSION(10), FACTURE(12);

    private final int id;

    CategorieEtat(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }
}
