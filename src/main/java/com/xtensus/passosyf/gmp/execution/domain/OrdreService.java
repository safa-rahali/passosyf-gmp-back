package com.xtensus.passosyf.gmp.execution.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

/**
 * Ordre de service d'une phase (table héritée {@code ordreservice}).
 *
 * @param interruptionJours jours retirés de la durée réelle, sur l'ordre de service de fin
 */
public record OrdreService(int id, int phaseId, String type, String libelle, LocalDate dateEffet, LocalDate dateEdition,
                           Integer interruptionJours) {

    public static final String DEBUT = "Début";
    public static final String FIN = "Fin";

    @JsonProperty
    public boolean debut() {
        return DEBUT.equals(type);
    }
}
