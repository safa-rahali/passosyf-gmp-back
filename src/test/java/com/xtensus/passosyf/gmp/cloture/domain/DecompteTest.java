package com.xtensus.passosyf.gmp.cloture.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Montant;
import com.xtensus.passosyf.gmp.cloture.domain.Decompte.Taux;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class DecompteTest {

    private static final Taux TAUX = new Taux(new BigDecimal("10"), new BigDecimal("25"), new BigDecimal("1.5"), BigDecimal.ONE, new BigDecimal("5"));

    @Test
    void deduitUneSeuleFoisLaRetenueDeGarantie() {
        Montant m = phase(-20);
        assertThat(m.garantie()).isEqualByComparingTo("119");
        assertThat(m.sourceTva()).isEqualByComparingTo("47.5");
        assertThat(m.sourceImpot()).isEqualByComparingTo("16.065");
        assertThat(m.penalite()).isEqualByComparingTo("23.8");
        assertThat(m.net()).isEqualByComparingTo("983.635");
    }

    @Test
    void plafonneLaPenalite() {
        assertThat(phase(-300).penalite()).isEqualByComparingTo("59.5");
    }

    @Test
    void lAvanceDUnePhaseNeCompensePasLeRetardDUneAutre() {
        Montant total = Decompte.total(List.of(phase(-20), phase(30), phase(null)));
        assertThat(total.joursRetard()).isEqualTo(20);
        assertThat(total.penalite()).isEqualByComparingTo("23.8");
    }

    private static Montant phase(Integer ecart) {
        return Decompte.phase(new BigDecimal("1000"), new BigDecimal("1190"), ecart, TAUX);
    }
}
