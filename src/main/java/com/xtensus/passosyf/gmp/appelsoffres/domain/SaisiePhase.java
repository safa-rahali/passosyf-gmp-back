package com.xtensus.passosyf.gmp.appelsoffres.domain;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SaisiePhase(
        @NotBlank @Size(max = 19) String code,
        @NotBlank @Size(max = 254) String libelle,
        @NotBlank @Size(max = 254) String objet,
        @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 3) BigDecimal montantHt,
        @NotNull Integer tvaId) {
}
