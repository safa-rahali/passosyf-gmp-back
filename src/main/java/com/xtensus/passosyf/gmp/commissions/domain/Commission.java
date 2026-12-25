package com.xtensus.passosyf.gmp.commissions.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/** @param nombreMembres nombre prévu, président compris */
public record Commission(int id, String intitule, String objet, int nombreMembres, LocalDateTime dateCreation,
                         Integer presidentId, int nombreAffectes, int nombreAppelsOffres) {

    @JsonProperty
    public boolean complete() {
        return presidentId != null && nombreAffectes == nombreMembres;
    }
}
