package com.xtensus.passosyf.gmp.parametrage.domain;

import java.util.Arrays;
import java.util.Optional;

/** Les deux jeux de paramètres hérités, de même structure. */
public enum JeuParametres {
    /** Paramètres de l'application (en-têtes, lien du portail, unité monétaire). */
    GENERAUX("generaux", "variables", "Paramètre"),
    /** Valeurs par défaut copiées dans chaque appel d'offres (plafonds d'avance, de caution, d'avenant). */
    MODELE_AO("modele-ao", "variablestemplate", "Paramètre du modèle AO");

    private final String code;
    private final String table;
    private final String objet;

    JeuParametres(String code, String table, String objet) {
        this.code = code;
        this.table = table;
        this.objet = objet;
    }

    public String table() {
        return table;
    }

    public String objet() {
        return objet;
    }

    public static Optional<JeuParametres> trouver(String code) {
        return Arrays.stream(values()).filter(j -> j.code.equals(code)).findFirst();
    }
}
