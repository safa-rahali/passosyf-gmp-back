package com.xtensus.passosyf.gmp.parametrage;

/** Référentiels vus des autres modules. */
public interface Referentiels {

    /** @param code nom du référentiel dans l'API, par exemple {@code villes} */
    boolean existe(String code, int id);

    /** Identifiant d'un état, désigné comme dans l'ancienne application par sa catégorie et son ordre. */
    int etat(CategorieEtat categorie, int ordre);
}
