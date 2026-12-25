package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.facturation.domain.Avance;
import com.xtensus.passosyf.gmp.facturation.domain.Caution;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import com.xtensus.passosyf.gmp.parametrage.Referentiels.Etat;
import java.math.BigDecimal;
import java.util.List;

/** Vue complète de la facturation d'un contrat. */
public record Facturation(Marche marche, boolean execute, Plafond cautionMarche, Plafond cautionAvenants, List<Caution> cautions, List<Lot> lots,
                          List<Avance> avances, List<Facture> factures, List<Etat> etatsAvance, List<Etat> etatsFacture) {

    /** Montants vides si le taux manque dans les paramètres de l'appel d'offres. */
    public record Plafond(BigDecimal taux, BigDecimal montant, BigDecimal engage, BigDecimal reste) {

        static Plafond de(BigDecimal taux, BigDecimal montant, BigDecimal engage) {
            return new Plafond(taux, montant, engage, montant == null ? null : montant.subtract(engage).max(BigDecimal.ZERO));
        }
    }

    /** @param avance plafond et engagement des avances en pour cent, et non en dinars */
    public record Lot(int id, String code, String libelle, boolean avenant, int etatOrdre, String etat, BigDecimal montantHt, BigDecimal montantTtc,
                      Plafond avance, Plafond cautionAvance, List<Phase> phases) {
    }

    /** @param acompteMaximal part encore ouverte à un acompte, en pour cent */
    public record Phase(int id, String code, String libelle, int etatOrdre, String etat, BigDecimal montantTtc, BigDecimal avancement,
                        BigDecimal acomptePourcentage, BigDecimal acompteTtc, BigDecimal acompteMaximal, boolean facturee) {
    }
}
