package com.xtensus.passosyf.gmp.parametrage.domain;

/**
 * Critère affecté à une catégorie de projet, avec ses propres valeurs : elles partent de celles du
 * critère et peuvent ensuite s'en écarter.
 *
 * @param id identifiant dans la catégorie : celui du critère
 */
public record CritereCategorie(int id, int critereId, String libelle, String typeLibelle, String natureLibelle,
                               Integer operateurId, boolean eliminatoire, Integer noteBareme, Integer valeurLimite) {
}
