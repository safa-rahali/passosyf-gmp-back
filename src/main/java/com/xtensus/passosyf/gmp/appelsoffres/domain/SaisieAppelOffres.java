package com.xtensus.passosyf.gmp.appelsoffres.domain;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Données saisies d'un appel d'offres : toutes obligatoires, comme dans l'ancien formulaire. */
public record SaisieAppelOffres(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 100) String intitule,
        @NotBlank @Size(max = 254) String objet,
        @NotNull Integer natureId,
        @NotNull Integer modeReglementId,
        @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 3) BigDecimal prixDocument,
        @NotNull @Min(1) @Max(99) Integer nombreLots,
        @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 3) BigDecimal coutEstime,
        @NotNull LocalDate datePublication,
        @NotNull LocalDate dateLimiteRetrait,
        @NotNull LocalDate dateLimiteRemise,
        @NotNull LocalDate dateOuverturePlis) {
}
