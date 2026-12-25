package com.xtensus.passosyf.gmp.appelsoffres.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Appel d'offres et l'avancement de sa saisie.
 *
 * @param nombreLots       nombre de lots fixé à l'avance
 * @param nombrePhases     somme des phases prévues par les lots saisis
 * @param etapeDepouillement état principal hérité ; 1 tant que le dépouillement n'a pas commencé
 */
public record AppelOffres(int id, String code, String intitule, String objet, Integer natureId, Integer modeReglementId,
                          BigDecimal prixDocument, BigDecimal coutEstime, int nombreLots, LocalDate datePublication,
                          LocalDate dateLimiteRetrait, LocalDate dateLimiteRemise, LocalDate dateOuverturePlis,
                          Integer dossierPpmId, String avis, String annulation, int etatId, String etat,
                          int etapeDepouillement, Integer cahierId, Integer commissionId, int lotsSaisis,
                          int nombrePhases, int phasesSaisies, boolean phasesCompletes, int nombreFournisseurs) {

    @JsonProperty
    public boolean lotsComplets() {
        return lotsSaisis == nombreLots;
    }
}
