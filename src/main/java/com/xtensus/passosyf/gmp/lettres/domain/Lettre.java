package com.xtensus.passosyf.gmp.lettres.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/**
 * Lettre établie. Son texte ne change plus : le PDF est toujours le même.
 *
 * @param contratId vide pour une relance
 */
public record Lettre(int id, TypeLettre type, int appelOffresId, String appelOffresCode, Integer contratId, int fournisseurId,
                     String destinataire, String objet, String corps, Integer delaiHeures, LocalDateTime creeeLe, String creeePar) {

    @JsonProperty
    public String reference() {
        return "%s-%05d".formatted(type.getPrefixe(), id);
    }
}
