package com.xtensus.passosyf.gmp.fournisseurs.domain;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Données saisies d'un fournisseur. Champs obligatoires : ceux de l'ancien formulaire. */
public record IdentiteFournisseur(
        @NotBlank @Size(max = 254) String raisonSociale,
        @NotBlank @Size(max = 254) String matriculeFiscal,
        @NotBlank @Size(max = 45) String registreCommerce,
        @NotNull Integer formeJuridiqueId,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 0) BigDecimal capital,
        @NotNull @PastOrPresent LocalDate dateCreation,
        @NotBlank @Size(max = 254) String rib,
        @NotBlank @Size(max = 254) String affiliationCnss,
        @NotEmpty List<@NotNull Integer> typesMarche,
        @NotBlank @Size(max = 10) String telephone,
        @NotBlank @Size(max = 10) String fax,
        @NotBlank @Email @Size(max = 250) String email,
        @NotBlank @Size(max = 250) String siteWeb,
        @NotBlank @Size(max = 254) String adresse,
        @NotNull @PositiveOrZero Integer codePostal,
        @NotNull Integer paysId,
        @NotNull Integer gouvernoratId,
        @NotNull Integer villeId,
        @NotBlank @Size(max = 254) String responsableNom,
        @NotBlank @Size(max = 254) String responsablePrenom,
        @Size(max = 30) String responsableIdentifiant,
        @Size(max = 20) String responsableTitre,
        @NotBlank @Email @Size(max = 250) String responsableEmail,
        @NotBlank @Size(max = 10) String responsableTelephone) {
}
