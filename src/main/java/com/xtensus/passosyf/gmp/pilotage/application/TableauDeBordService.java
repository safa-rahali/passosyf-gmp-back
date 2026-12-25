package com.xtensus.passosyf.gmp.pilotage.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres.Avancement;
import com.xtensus.passosyf.gmp.commissions.Commissions;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.depouillement.Candidatures;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Compte les appels d'offres et les contrats du périmètre de l'utilisateur connecté. L'ancien écran comptait toute la base. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TableauDeBordService {

    private static final int ECHEANCES_AFFICHEES = 5;
    /** Un contrat résilié se range après tous les autres. */
    private static final int DERNIER = 99;

    private final AppelsOffres appelsOffres;
    private final Marches marches;
    private final Fournisseurs fournisseurs;
    private final Commissions commissions;
    private final Candidatures candidatures;
    private final UtilisateurCourant utilisateur;
    private final Horloge horloge;

    /** @param contrats, references vides pour un rôle qui n'y a pas accès */
    public record TableauDeBord(SuiviAppelsOffres appelsOffres, List<Echeance> echeances, SuiviContrats contrats, References references) {
    }

    /** @param montantTtc vide pour les appels d'offres */
    public record Part(String libelle, long nombre, BigDecimal montantTtc) {
    }

    public record SuiviAppelsOffres(int total, List<Part> etats, long sansCahier, long sansCommission) {
    }

    /** @param montantTtc montant initial des contrats non résiliés */
    public record SuiviContrats(int total, List<Part> etats, BigDecimal montantTtc) {
    }

    public record Echeance(int appelOffresId, String code, String intitule, String nature, LocalDate date) {
    }

    /** @param soumissionnaires fournisseurs ayant soumissionné dans le périmètre */
    public record References(int fournisseurs, int soumissionnaires, int commissions, int cahiers) {
    }

    public TableauDeBord obtenir() {
        List<Avancement> liste = appelsOffres.avancements();
        return new TableauDeBord(suivi(liste), echeances(liste),
                aUnRole(Roles.ADMIN, Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI, Roles.FINANCIER, Roles.LECTEUR) ? suiviContrats() : null,
                aUnRole(Roles.ADMIN, Roles.GESTIONNAIRE_AO, Roles.LECTEUR) ? new References(fournisseurs.nombre(),
                        candidatures.fournisseursAyantSoumissionne(), commissions.nombre(), appelsOffres.nombreCahiers()) : null);
    }

    private static SuiviAppelsOffres suivi(List<Avancement> liste) {
        List<Avancement> actifs = liste.stream().filter(ao -> !ao.annule()).toList();
        return new SuiviAppelsOffres(liste.size(), parts(liste, Avancement::etatId, Avancement::etat, _ -> null),
                actifs.stream().filter(ao -> !ao.cahierAffecte()).count(), actifs.stream().filter(ao -> !ao.commissionAffectee()).count());
    }

    private SuiviContrats suiviContrats() {
        List<Marche> liste = marches.lister();
        return new SuiviContrats(liste.size(), parts(liste, m -> m.resilie() ? DERNIER : m.etatOrdre(), Marche::etat, TableauDeBordService::somme),
                somme(liste.stream().filter(m -> !m.resilie()).toList()));
    }

    private List<Echeance> echeances(List<Avancement> liste) {
        return liste.stream().filter(ao -> !ao.annule()).flatMap(ao -> Stream.of(echeance(ao, "Remise des offres", ao.dateLimiteRemise()),
                        echeance(ao, "Ouverture des plis", ao.dateOuverturePlis())))
                .filter(e -> e.date() != null && !e.date().isBefore(horloge.aujourdhui()))
                .sorted(Comparator.comparing(Echeance::date).thenComparing(Echeance::code)).limit(ECHEANCES_AFFICHEES).toList();
    }

    private static Echeance echeance(Avancement ao, String nature, LocalDate date) {
        return new Echeance(ao.id(), ao.code(), ao.intitule(), nature, date);
    }

    private static <T> List<Part> parts(List<T> elements, Function<T, Integer> rang, Function<T, String> libelle,
                                        Function<Collection<T>, BigDecimal> montant) {
        return elements.stream().collect(Collectors.groupingBy(rang, TreeMap::new, Collectors.toList())).values().stream()
                .map(groupe -> new Part(libelle.apply(groupe.getFirst()), groupe.size(), montant.apply(groupe))).toList();
    }

    private static BigDecimal somme(Collection<Marche> contrats) {
        return contrats.stream().map(Marche::montantTtc).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean aUnRole(String... roles) {
        return Stream.of(roles).anyMatch(utilisateur::aRole);
    }
}
