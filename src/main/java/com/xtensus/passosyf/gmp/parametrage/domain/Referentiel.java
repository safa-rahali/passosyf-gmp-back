package com.xtensus.passosyf.gmp.parametrage.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Description d'un référentiel simple : table héritée, champs gérés et contraintes. Tables et colonnes
 * viennent uniquement de {@link CatalogueReferentiels}, jamais de la requête.
 *
 * @param code         nom dans l'API
 * @param objet        désignation dans le journal
 * @param tri          colonnes de tri
 * @param usages       colonnes qui désignent un élément du référentiel : un élément utilisé ne se supprime pas
 * @param proteges     identifiants écrits en dur dans les règles : jamais supprimés
 * @param lectureSeule référentiel technique (états) : consultation seulement
 */
public record Referentiel(String code, String objet, String table, String colonneId, String tri, List<Champ> champs,
                          List<Usage> usages, Set<Integer> proteges, boolean lectureSeule) {

    public enum TypeChamp { TEXTE, ENTIER, DECIMAL, BOOLEEN, REFERENCE }

    /** @param reference référentiel parent, pour {@link TypeChamp#REFERENCE} */
    public record Champ(String nom, String colonne, TypeChamp type, String intitule, boolean obligatoire, int max,
                        String reference) {
    }

    public record Usage(String table, String colonne) {
    }

    public Optional<Champ> champ(String nom) {
        return champs.stream().filter(c -> c.nom().equals(nom)).findFirst();
    }
}
