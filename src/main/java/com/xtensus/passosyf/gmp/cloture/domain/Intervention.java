package com.xtensus.passosyf.gmp.cloture.domain;

import java.time.LocalDate;

/** Demande d'intervention pendant la garantie d'un lot. */
public record Intervention(int id, int lotId, String libelle, String objet, LocalDate dateDemande, String demandeur, int typeId, String type,
                           int prioriteId, String priorite, int statutId, String statut) {
}
