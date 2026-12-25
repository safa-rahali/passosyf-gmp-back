package com.xtensus.passosyf.gmp.execution.infrastructure;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Cautions définitives d'un contrat, à lire par le module Facturation dès qu'il existe (lot 8). */
@Repository
@RequiredArgsConstructor
public class CautionsLecture {

    private final JdbcClient jdbc;

    public BigDecimal totalDefinitives(int marcheId) {
        return jdbc.sql("""
                        SELECT COALESCE(SUM(CAST(cautionDefinitveMontant AS DECIMAL(20, 3))), 0) FROM cautiondefinitive
                        WHERE marcheReference = :id AND cautionDefinitveType = 'Marche'""").param("id", marcheId).query(BigDecimal.class).single();
    }
}
