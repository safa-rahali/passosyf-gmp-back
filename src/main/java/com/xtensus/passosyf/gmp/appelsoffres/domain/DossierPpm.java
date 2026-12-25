package com.xtensus.passosyf.gmp.appelsoffres.domain;

import java.time.LocalDate;

/** Dossier validé dans PPM, à l'origine d'un appel d'offres. */
public record DossierPpm(int id, String reference, String libelle, int autoriteId, String autorite, Integer typeMarcheId,
                         String modePassation, LocalDate dateLancement, LocalDate dateAttribution) {
}
