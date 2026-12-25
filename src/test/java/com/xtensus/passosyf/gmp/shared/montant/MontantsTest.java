package com.xtensus.passosyf.gmp.shared.montant;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MontantsTest {

    @Test
    void calculeLeTtcAuMillime() {
        assertThat(Montants.ttc(new BigDecimal("1000000.005"), new BigDecimal("19"))).isEqualByComparingTo("1190000.006");
        assertThat(Montants.ttc(new BigDecimal("100"), BigDecimal.ZERO)).isEqualByComparingTo("100");
    }
}
