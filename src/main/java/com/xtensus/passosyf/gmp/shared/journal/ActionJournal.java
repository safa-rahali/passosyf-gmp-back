package com.xtensus.passosyf.gmp.shared.journal;

import lombok.Getter;

/** Actions journalisées ; le libellé est celui de la table héritée {@code xtelog}. */
@Getter
public enum ActionJournal {
    AJOUT("ajout"),
    MODIFICATION("modification"),
    SUPPRESSION("suppression"),
    /** Validation d'une étape du suivi. */
    VALIDATION("validation");

    private final String libelle;

    ActionJournal(String libelle) {
        this.libelle = libelle;
    }
}
