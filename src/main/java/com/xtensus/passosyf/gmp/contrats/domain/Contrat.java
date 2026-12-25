package com.xtensus.passosyf.gmp.contrats.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Contrat (table héritée {@code marche}).
 *
 * @param fournisseurId titulaire ; vide si un contrat hérité n'a plus de résultat de dépouillement
 * @param notifieLe     annonce de l'attribution par la nouvelle application
 */
public record Contrat(int id, String code, String libelle, String objet, int appelOffresId, String appelOffresCode, String appelOffresIntitule,
                      Integer fournisseurId, int etatId, int etatOrdre, String etat, LocalDate dateSignature, LocalDate dateCreation, int nombreLots,
                      BigDecimal montantHt, BigDecimal montantTtc, String motifResiliation, LocalDate dateResiliation,
                      String objetResiliation, LocalDateTime notifieLe) {
}
