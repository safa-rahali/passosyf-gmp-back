package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.application.DossiersPpm;
import com.xtensus.passosyf.gmp.appelsoffres.domain.DossierPpm;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Dossiers de PPM copiés dans {@code gmp_dossier_ppm} ; une API ou Kafka les alimentera plus tard. */
@Repository
@RequiredArgsConstructor
class DossiersPpmCopieLocale implements DossiersPpm {

    private static final String SELECTION = """
            SELECT d.id, d.reference, d.libelle, d.autorite_id, a.libelle AS autorite, d.type_marche_id, d.mode_passation,
                   d.date_lancement, d.date_attribution
            FROM gmp_dossier_ppm d JOIN gmp_autorite a ON a.id = d.autorite_id\s""";

    private final JdbcClient jdbc;

    @Override
    public List<DossierPpm> valides(int etatId, LocalDate dateMinimale) {
        return jdbc.sql(SELECTION + """
                        WHERE d.etat_id = :etat AND d.date_dossier >= :date
                          AND NOT EXISTS (SELECT 1 FROM gmp_dossier_ppm p WHERE p.code = d.code AND p.id > d.id
                                          AND p.etat_id = :etat AND p.date_dossier >= :date)
                        ORDER BY d.id DESC""")
                .param("etat", etatId).param("date", dateMinimale).query(DossierPpm.class).list();
    }

    @Override
    public Optional<DossierPpm> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE d.id = :id").param("id", id).query(DossierPpm.class).optional();
    }
}
