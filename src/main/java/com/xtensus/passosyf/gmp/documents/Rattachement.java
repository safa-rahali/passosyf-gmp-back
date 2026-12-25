package com.xtensus.passosyf.gmp.documents;

/** Élément auquel un document est joint. */
public record Rattachement(Type type, int id) {

    /**
     * Une colonne de la table {@code document} par type ; catégorie héritée quand l'ancien code en pose une.
     * Les types sans colonne passent par {@code gmp_document_lien}.
     */
    public enum Type {
        APPEL_OFFRES("documentAppelOffreId", 1, "AppelOffre"),
        LISTE_ROUGE("documentSoumissionnaireblacklist", null, "ListeRouge"),
        FOURNISSEUR("documentSoumissionnaire", null, "Fournisseur"),
        // Les trois suivants : un message de l'échange, et non l'échange lui-même.
        CLARIFICATION("correspondanceClrHisId", 5, "Clarification"),
        PLAINTE("documentPlainteId", 4, "Plainte"),
        CORRESPONDANCE("correspondanceClrHisId", 6, "Correspondance"),
        MARCHE("Marche"),
        AVENANT("Avenant"),
        ORDRE_SERVICE("OrdreService"),
        FICHE_SUIVI("FicheSuivi"),
        // Procès-verbal de validation de la phase.
        PHASE("Phase"),
        CAUTION("Caution"),
        AVANCE("Avance"),
        FACTURE("Facture"),
        PV_LOT("PvLot"),
        PV_MARCHE("PvMarche"),
        INTERVENTION("Intervention"),
        FICHE_INTERVENTION("FicheIntervention");

        private final String colonne;
        private final Integer categorieId;
        private final String dossier;

        Type(String colonne, Integer categorieId, String dossier) {
            this.colonne = colonne;
            this.categorieId = categorieId;
            this.dossier = dossier;
        }

        Type(String dossier) {
            this(null, null, dossier);
        }

        /** Vide pour un type lié par {@code gmp_document_lien}. */
        public String colonne() {
            return colonne;
        }

        public Integer categorieId() {
            return categorieId;
        }

        public String dossier() {
            return dossier;
        }
    }
}
