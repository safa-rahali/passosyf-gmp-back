package com.xtensus.passosyf.gmp.commissions.infrastructure;

import com.xtensus.passosyf.gmp.commissions.domain.Commission;
import com.xtensus.passosyf.gmp.commissions.domain.Personne;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code commission}, {@code utilisateurscommission} et {@code utilisateurs}. */
@Repository
@RequiredArgsConstructor
public class CommissionJdbc {

    private static final String SELECTION = """
            SELECT c.commissionReference AS id, c.commissionIntitule AS intitule, c.commissionObjet AS objet,
                   COALESCE(c.commissionNbrMembres, 0) AS nombreMembres, c.commissionDateCreation AS dateCreation,
                   c.commisssionPresidentMatricule AS presidentId,
                   (SELECT COUNT(*) FROM utilisateurscommission m WHERE m.commissionReference = c.commissionReference)
                       + IF(c.commisssionPresidentMatricule IS NULL, 0, 1) AS nombreAffectes,
                   (SELECT COUNT(*) FROM commissionappeloffre a WHERE a.commissionReference = c.commissionReference) AS nombreAppelsOffres
            FROM commission c\s""";

    private static final String PERSONNE = """
            SELECT u.utilisateursMatricule AS id, u.utilisateursNom AS nom, u.utilisateursPrenom AS prenom,
                   u.utilisateursLogin AS identifiant
            FROM utilisateurs u\s""";

    private final JdbcClient jdbc;

    public List<Commission> lister() {
        return jdbc.sql(SELECTION + "ORDER BY c.commissionReference DESC").query(Commission.class).list();
    }

    public Optional<Commission> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE c.commissionReference = :id").param("id", id).query(Commission.class).optional();
    }

    public int creer(String intitule, String objet, int nombreMembres, LocalDateTime date, int etatId) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO commission (etatId, commissionIntitule, commissionObjet, commissionNbrMembres, commissionDateCreation)
                        VALUES (:etat, :intitule, :objet, :nombre, :date)""")
                .param("etat", etatId).param("intitule", intitule).param("objet", objet).param("nombre", nombreMembres)
                .param("date", date).update(cle);
        return cle.getKey().intValue();
    }

    public void modifier(int id, String intitule, String objet, int nombreMembres) {
        jdbc.sql("""
                        UPDATE commission SET commissionIntitule = :intitule, commissionObjet = :objet, commissionNbrMembres = :nombre
                        WHERE commissionReference = :id""")
                .param("intitule", intitule).param("objet", objet).param("nombre", nombreMembres).param("id", id).update();
    }

    public void composer(int id, int presidentId, List<Integer> membres) {
        jdbc.sql("UPDATE commission SET commisssionPresidentMatricule = :president WHERE commissionReference = :id")
                .param("president", presidentId).param("id", id).update();
        jdbc.sql("DELETE FROM utilisateurscommission WHERE commissionReference = :id").param("id", id).update();
        for (Integer membre : membres) {
            jdbc.sql("INSERT INTO utilisateurscommission (commissionReference, utilisateursMatricule) VALUES (:id, :membre)")
                    .param("id", id).param("membre", membre).update();
        }
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM utilisateurscommission WHERE commissionReference = :id").param("id", id).update();
        jdbc.sql("DELETE FROM commission WHERE commissionReference = :id").param("id", id).update();
    }

    public List<Personne> membres(int id) {
        return jdbc.sql(PERSONNE + """
                        JOIN utilisateurscommission m ON m.utilisateursMatricule = u.utilisateursMatricule
                        WHERE m.commissionReference = :id ORDER BY nom, prenom""")
                .param("id", id).query(Personne.class).list();
    }

    /** Commissions présidées par la personne de cet identifiant, ou dont elle est membre. */
    public List<Integer> commissionsDe(String identifiant) {
        return jdbc.sql("""
                        SELECT c.commissionReference FROM commission c
                        JOIN utilisateurs u ON LOWER(u.utilisateursLogin) = LOWER(:identifiant)
                        WHERE c.commisssionPresidentMatricule = u.utilisateursMatricule
                           OR EXISTS (SELECT 1 FROM utilisateurscommission m WHERE m.commissionReference = c.commissionReference
                                      AND m.utilisateursMatricule = u.utilisateursMatricule)""")
                .param("identifiant", identifiant).query(Integer.class).list();
    }

    public List<Personne> personnes() {
        return jdbc.sql(PERSONNE + "ORDER BY nom, prenom").query(Personne.class).list();
    }

    public Optional<Personne> personne(int id) {
        return jdbc.sql(PERSONNE + "WHERE u.utilisateursMatricule = :id").param("id", id).query(Personne.class).optional();
    }

    public void creerPersonne(Personne p) {
        jdbc.sql("""
                        INSERT INTO utilisateurs (utilisateursMatricule, utilisateursNom, utilisateursPrenom, utilisateursLogin)
                        VALUES (:id, :nom, :prenom, :identifiant)""")
                .param("id", p.id()).param("nom", p.nom()).param("prenom", p.prenom()).param("identifiant", p.identifiant()).update();
    }

    public void modifierPersonne(Personne p) {
        jdbc.sql("""
                        UPDATE utilisateurs SET utilisateursNom = :nom, utilisateursPrenom = :prenom, utilisateursLogin = :identifiant
                        WHERE utilisateursMatricule = :id""")
                .param("id", p.id()).param("nom", p.nom()).param("prenom", p.prenom()).param("identifiant", p.identifiant()).update();
    }

    public boolean siege(int personneId) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM commission WHERE commisssionPresidentMatricule = :id)
                            OR EXISTS (SELECT 1 FROM utilisateurscommission WHERE utilisateursMatricule = :id)""")
                .param("id", personneId).query(Boolean.class).single();
    }

    public void supprimerPersonne(int id) {
        jdbc.sql("DELETE FROM utilisateurs WHERE utilisateursMatricule = :id").param("id", id).update();
    }
}
