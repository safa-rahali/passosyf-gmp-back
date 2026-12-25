package com.xtensus.passosyf.gmp.parametrage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Référentiels vus des autres modules. */
public interface Referentiels {

    /** @param code nom du référentiel dans l'API, par exemple {@code villes} */
    boolean existe(String code, int id);

    /** Valeur d'un champ d'un élément, par le nom du champ dans l'API. */
    Optional<Object> valeur(String code, int id, String champ);

    /** Taux en pour cent, ou vide si l'identifiant est inconnu. */
    Optional<BigDecimal> tauxTva(int id);

    /** Identifiant d'un état, désigné comme dans l'ancienne application par sa catégorie et son ordre. */
    int etat(CategorieEtat categorie, int ordre);

    record Etat(int id, String libelle, int ordre) {
    }

    /** États d'une catégorie, dans leur ordre. */
    List<Etat> etats(CategorieEtat categorie);
}
