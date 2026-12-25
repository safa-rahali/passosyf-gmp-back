package com.xtensus.passosyf.gmp.parametrage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Paramètres vus des autres modules. Les règles les lisent par leur nom. */
public interface Parametres {

    /** Valeur d'une règle de gestion ; erreur métier claire si elle n'est pas renseignée. */
    BigDecimal regle(String code);

    /** Comme {@link #regle}, pour un calcul qui s'affiche sans la valeur. */
    Optional<BigDecimal> regleFacultative(String code);

    LocalDate dateRegle(String code);

    /** Contenu d'un paramètre général (en-têtes, lien du portail). */
    Optional<String> texte(String libelle);

    /** Valeur numérique d'un paramètre général. */
    Optional<BigDecimal> valeur(String libelle);

    /** Valeurs copiées dans chaque nouvel appel d'offres. */
    List<Modele> modeleAppelOffres();

    record Modele(String libelle, BigDecimal valeur, String symbole, String contenu, Integer ordre) {
    }
}
