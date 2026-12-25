package com.xtensus.passosyf.gmp.parametrage.domain;

import java.util.Arrays;
import java.util.Optional;

/** Jeux de paramètres : les deux premiers sont hérités. */
public enum JeuParametres {
    /** Paramètres de l'application (en-têtes, lien du portail, unité monétaire). */
    GENERAUX("generaux", "variables", "variablesLibelle", "Paramètre"),
    /** Valeurs par défaut copiées dans chaque appel d'offres (plafonds d'avance, de caution, d'avenant). */
    MODELE_AO("modele-ao", "variablestemplate", "variablesLibelle", "Paramètre du modèle AO"),
    /** Règles de gestion autrefois écrites en dur dans le code. */
    REGLES("regles", "gmp_parametre", "code", "Règle de gestion");

    private final String code;
    private final String table;
    private final String colonneLibelle;
    private final String objet;

    JeuParametres(String code, String table, String colonneLibelle, String objet) {
        this.code = code;
        this.table = table;
        this.colonneLibelle = colonneLibelle;
        this.objet = objet;
    }

    public String table() {
        return table;
    }

    public String colonneLibelle() {
        return colonneLibelle;
    }

    /** Nom réel d'une colonne : « variablesValeur » dans les tables héritées, « valeur » sinon. */
    public String colonne(String nom) {
        return this == REGLES ? nom : "variables" + Character.toUpperCase(nom.charAt(0)) + nom.substring(1);
    }

    public String objet() {
        return objet;
    }

    public static Optional<JeuParametres> trouver(String code) {
        return Arrays.stream(values()).filter(j -> j.code.equals(code)).findFirst();
    }
}
