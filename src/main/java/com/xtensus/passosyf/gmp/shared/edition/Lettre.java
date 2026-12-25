package com.xtensus.passosyf.gmp.shared.edition;

import java.time.LocalDate;

/** Lettre à produire en PDF, sur une page à l'en-tête de l'organisme. */
public record Lettre(String reference, LocalDate date, String destinataire, String objet, String corps) {
}
