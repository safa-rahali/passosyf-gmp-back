package com.xtensus.passosyf.gmp.shared.edition;

/** Textes communs à tous les rapports, tenus dans le paramétrage. */
public interface EnTetes {

    /**
     * @param institution ministère, organisme et ville, une ligne par texte renseigné
     * @param pied        nom du projet, en pied de page
     */
    record Textes(String republique, String institution, String pied) {
    }

    Textes textes();
}
