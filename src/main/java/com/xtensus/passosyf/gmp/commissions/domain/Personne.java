package com.xtensus.passosyf.gmp.commissions.domain;

/**
 * Personne pouvant siéger (table héritée {@code utilisateurs}). Le mot de passe hérité n'est jamais lu.
 *
 * @param id          matricule
 * @param identifiant nom d'utilisateur Keycloak : il rattache le compte à la personne
 */
public record Personne(int id, String nom, String prenom, String identifiant) {
}
