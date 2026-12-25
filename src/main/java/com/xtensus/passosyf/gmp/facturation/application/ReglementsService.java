package com.xtensus.passosyf.gmp.facturation.application;

import com.xtensus.passosyf.gmp.facturation.Reglements;
import com.xtensus.passosyf.gmp.facturation.domain.Avance;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import com.xtensus.passosyf.gmp.facturation.infrastructure.AvanceJdbc;
import com.xtensus.passosyf.gmp.facturation.infrastructure.FactureJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ReglementsService implements Reglements {

    /** Rang de l'état « accordée ». */
    private static final int ACCORDEE = 2;

    private final AvanceJdbc avances;
    private final FactureJdbc factures;
    private final Referentiels referentiels;

    @Override
    public List<ReglementsLot> lire(List<Integer> lots) {
        int accordee = referentiels.etat(CategorieEtat.AVANCE, ACCORDEE);
        List<Avance> accordees = avances.lister(lots).stream().filter(a -> a.etatId() == accordee).toList();
        List<Facture> liste = factures.lister(lots);
        return lots.stream().map(lot -> new ReglementsLot(lot, total(accordees.stream().filter(a -> a.lotId() == lot).map(Avance::montantTtc)),
                net(liste, lot, Facture.Type.ACOMPTE), net(liste, lot, Facture.Type.FACTURE))).toList();
    }

    private static BigDecimal net(List<Facture> factures, int lot, Facture.Type type) {
        return total(factures.stream().filter(f -> f.lotId() == lot && f.type() == type).flatMap(f -> f.lignes().stream())
                .map(l -> l.montantTtc().subtract(l.acomptesTtc())));
    }

    private static BigDecimal total(Stream<BigDecimal> montants) {
        return montants.reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
