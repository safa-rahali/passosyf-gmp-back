package com.xtensus.passosyf.gmp.echanges.application;

import com.xtensus.passosyf.gmp.documents.Rattachement;

/** Clarifications et correspondances partagent leurs tables ; les plaintes ont les leurs. */
public enum TypeEchange {

    CLARIFICATION(103, 96, 99, Rattachement.Type.CLARIFICATION),
    CORRESPONDANCE(103, 96, 99, Rattachement.Type.CORRESPONDANCE),
    PLAINTE(17, 90, 95, Rattachement.Type.PLAINTE);

    private final int categorieEtat;
    private final int etatInitial;
    private final int etatCloture;
    private final Rattachement.Type document;

    TypeEchange(int categorieEtat, int etatInitial, int etatCloture, Rattachement.Type document) {
        this.categorieEtat = categorieEtat;
        this.etatInitial = etatInitial;
        this.etatCloture = etatCloture;
        this.document = document;
    }

    public int categorieEtat() {
        return categorieEtat;
    }

    /** État posé par le portail, qu'une réponse ne peut pas remettre. */
    public int etatInitial() {
        return etatInitial;
    }

    /** Un échange clôturé ne reçoit plus de réponse. */
    public int etatCloture() {
        return etatCloture;
    }

    public Rattachement.Type document() {
        return document;
    }
}
