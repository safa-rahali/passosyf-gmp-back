package com.xtensus.passosyf.gmp.appelsoffres.domain;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** @param noteTechnique note minimale en pour cent ; absente, la valeur du paramétrage s'applique (Q12) */
public record SaisieLot(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 254) String libelle,
        @NotBlank @Size(max = 254) String objet,
        @NotNull Integer secteurId,
        @NotNull @Min(1) @Max(99) Integer nombrePhases,
        @NotNull @Min(1) @Max(999) Integer dureeExecution,
        @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 3) BigDecimal montantHt,
        @NotNull Integer tvaId,
        @PositiveOrZero @DecimalMax("100") BigDecimal noteTechnique) {
}
