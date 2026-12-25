package com.xtensus.passosyf.gmp.lettres.domain;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Getter;

@Getter
public enum TypeLettre {

    ACCEPTATION("Lettre d'acceptation", "ACC", "organisme", "fournisseur", "code_ao", "objet_ao", "code_contrat", "objet_contrat", "montant_ttc",
            "date_signature"),
    RELANCE("Lettre de relance", "REL", "organisme", "fournisseur", "code_ao", "objet_ao", "pieces", "delai");

    private static final Pattern REPERE = Pattern.compile("\\{([a-z_]+)}");

    private final String libelle;
    private final String prefixe;
    /** Repères du modèle, écrits entre accolades. */
    private final List<String> reperes;

    TypeLettre(String libelle, String prefixe, String... reperes) {
        this.libelle = libelle;
        this.prefixe = prefixe;
        this.reperes = List.of(reperes);
    }

    /** Vrai si tous les repères du texte sont connus : la lettre partirait sinon avec le nom du repère. */
    public boolean accepte(String texte) {
        return REPERE.matcher(texte).results().allMatch(r -> reperes.contains(r.group(1)));
    }

    public static String remplir(String texte, Map<String, String> valeurs) {
        return REPERE.matcher(texte).replaceAll(r -> Matcher.quoteReplacement(valeurs.getOrDefault(r.group(1), r.group())));
    }
}
