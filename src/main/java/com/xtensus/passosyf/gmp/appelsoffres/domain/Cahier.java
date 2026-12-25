package com.xtensus.passosyf.gmp.appelsoffres.domain;

import java.util.List;

/** Cahier des charges général : ses critères sont répartis en clauses. */
public record Cahier(int id, String code, String libelle, int nombreAppelsOffres, List<CritereCahier> criteres) {

    /**
     * @param typeId       1 CCAG, 2 CCAP, 3 CCTP, 4 CPS
     * @param typeCritereId 1 pour un critère administratif
     */
    public record CritereCahier(int critereId, int typeId, String libelle, Integer typeCritereId, boolean eliminatoire,
                                Integer noteBareme, Integer operateurId, Integer valeurLimite) {
    }
}
