package com.xtensus.passosyf.gmp.contrats.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats.LotDepouille;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats.MontantPhase;
import com.xtensus.passosyf.gmp.contrats.AttributionAnnoncee;
import com.xtensus.passosyf.gmp.contrats.domain.Contrat;
import com.xtensus.passosyf.gmp.contrats.infrastructure.ContratJdbc;
import com.xtensus.passosyf.gmp.contrats.infrastructure.ContratJdbc.MontantLot;
import com.xtensus.passosyf.gmp.depouillement.Attributions;
import com.xtensus.passosyf.gmp.depouillement.Attributions.Attribution;
import com.xtensus.passosyf.gmp.depouillement.Attributions.PhaseAttribuee;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contrats, dans le périmètre des appels d'offres de l'utilisateur connecté. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContratService {

    /** Identifiant écrit dans l'ancien code. */
    static final int ETAT_RESILIE = 28;

    private final ContratJdbc contrats;
    private final AppelsOffres appelsOffres;
    private final SuiviContrats suivi;
    private final Attributions attributions;
    private final Fournisseurs fournisseurs;
    private final Referentiels referentiels;
    private final UtilisateurCourant utilisateur;
    private final ApplicationEventPublisher evenements;
    private final Journal journal;
    private final Horloge horloge;

    public record Ligne(Contrat contrat, String titulaire) {
    }

    /** @param modifiable contrat signé dont l'exécution n'a pas commencé : correction et résiliation possibles */
    public record Fiche(Contrat contrat, String titulaire, List<LotContrat> lots, boolean modifiable, boolean supprimable) {
    }

    public record LotContrat(int id, String code, String libelle, Integer garantieJours, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    /** Appel d'offres dépouillé dont des lots attribués attendent leur contrat. */
    public record AConclure(int appelOffresId, String code, String intitule, String objet, List<LotAttribue> lots) {
    }

    public record LotAttribue(int id, String code, String libelle, int fournisseurId, String raisonSociale, boolean exclu, BigDecimal note,
                              BigDecimal montantHt, BigDecimal montantTtc) {
    }

    /** @param garanties période de garantie, en jours, par lot du contrat */
    public record Saisie(String code, String libelle, String objet, LocalDate dateSignature, Map<Integer, Integer> garanties) {
    }

    public List<Ligne> lister() {
        Set<Integer> visibles = new HashSet<>(appelsOffres.accessibles());
        List<Contrat> liste = contrats.lister().stream().filter(c -> visibles.contains(c.appelOffresId())).toList();
        Map<Integer, String> noms = resumes(liste.stream().map(Contrat::fournisseurId).filter(Objects::nonNull).toList()).values().stream()
                .collect(Collectors.toMap(Fournisseurs.Resume::id, Fournisseurs.Resume::raisonSociale));
        return liste.stream().map(c -> new Ligne(c, noms.get(c.fournisseurId()))).toList();
    }

    public Fiche obtenir(int id) {
        Contrat c = lire(id);
        Map<Integer, MontantLot> montants = contrats.montants(id).stream().collect(Collectors.toMap(MontantLot::lotId, m -> m));
        List<LotContrat> lots = lots(c).stream().map(l -> new LotContrat(l.id(), l.code(), l.libelle(), l.garantieJours(),
                montants.get(l.id()).montantHt(), montants.get(l.id()).montantTtc())).toList();
        return new Fiche(c, titulaire(c), lots, signe(c), signe(c) && !contrats.aDesElementsLies(id));
    }

    Ligne ligne(int id) {
        Contrat c = lire(id);
        return new Ligne(c, titulaire(c));
    }

    public List<AConclure> aConclure() {
        return suivi.depouilles().stream().map(ao -> new AConclure(ao.id(), ao.code(), ao.intitule(), ao.objet(), lotsAttribues(ao.id())))
                .filter(ao -> !ao.lots().isEmpty()).toList();
    }

    @Transactional
    public Fiche creer(int appelOffresId, Saisie s) {
        Erreurs.INTROUVABLE.si(suivi.depouilles().stream().noneMatch(ao -> ao.id() == appelOffresId));
        suivi.verrouiller(appelOffresId);
        Map<Integer, Attribution> attribues = attributions.attributions(appelOffresId).stream()
                .collect(Collectors.toMap(Attribution::lotId, a -> a));
        List<LotDepouille> lots = suivi.lots(appelOffresId);
        Set<Integer> libres = lots.stream().filter(l -> l.marcheId() == null && attribues.containsKey(l.id())).map(LotDepouille::id)
                .collect(Collectors.toSet());
        Set<Integer> choisis = s.garanties().keySet();
        Erreurs.LOTS.si(choisis.isEmpty() || !libres.containsAll(choisis));
        List<Integer> titulaires = choisis.stream().map(l -> attribues.get(l).fournisseurId()).distinct().toList();
        Erreurs.FOURNISSEURS.si(titulaires.size() > 1);
        Erreurs.EXCLU.si(fournisseurs.exclu(titulaires.getFirst(), horloge.aujourdhui()));
        Erreurs.SANS_MONTANT.si(choisis.stream().anyMatch(l -> attribues.get(l).phases().isEmpty()));
        controler(0, s);

        List<PhaseAttribuee> phases = choisis.stream().flatMap(l -> attribues.get(l).phases().stream()).toList();
        int id = contrats.creer(appelOffresId, s.code().strip(), s.libelle().strip(), s.objet().strip(), s.dateSignature(),
                referentiels.etat(CategorieEtat.MARCHE, 1), choisis.size(), titulaires.getFirst(), phases, horloge.maintenant(),
                utilisateur.identifiant());
        choisis.forEach(l -> suivi.rattacher(l, id, s.garanties().get(l), attribues.get(l).phases().stream()
                .map(p -> new MontantPhase(p.phaseId(), p.tvaId(), p.montantHt(), p.montantTtc())).toList()));
        if (choisis.containsAll(libres)) {
            suivi.conclure(appelOffresId);
        }
        tracer(ActionJournal.AJOUT, "Contrat", s.code());
        return obtenir(id);
    }

    @Transactional
    public Fiche modifier(int id, Saisie s) {
        Contrat c = contratSigne(id);
        Set<Integer> lots = lots(c).stream().map(LotDepouille::id).collect(Collectors.toSet());
        Erreurs.LOTS_GARANTIE.si(!lots.equals(s.garanties().keySet()));
        controler(id, s);
        contrats.modifier(id, s.code().strip(), s.libelle().strip(), s.objet().strip(), s.dateSignature());
        s.garanties().forEach(suivi::changerGarantie);
        tracer(ActionJournal.MODIFICATION, "Contrat", s.code());
        return obtenir(id);
    }

    @Transactional
    public void supprimer(int id) {
        Contrat c = contratSigne(id);
        Erreurs.LIE.si(contrats.aDesElementsLies(id));
        suivi.detacher(c.appelOffresId(), id);
        contrats.supprimer(id);
        tracer(ActionJournal.SUPPRESSION, "Contrat", c.code());
    }

    @Transactional
    public Fiche resilier(int id, int motifId, LocalDate date, String objet) {
        Contrat c = contratSigne(id);
        Erreurs.MOTIF.si(!referentiels.existe("motifs", motifId));
        Erreurs.DATE_RESILIATION.si(date.isAfter(horloge.aujourdhui()) || c.dateSignature() != null && date.isBefore(c.dateSignature()));
        contrats.resilier(id, ETAT_RESILIE, motifId, date, objet == null || objet.isBlank() ? null : objet.strip());
        tracer(ActionJournal.MODIFICATION, "Résiliation du contrat", c.code());
        return obtenir(id);
    }

    /**
     * Prévient le titulaire et les fournisseurs non retenus ; l'attributaire d'un autre lot n'est pas « non retenu ».
     * Une nouvelle annonce n'envoie que les e-mails qui n'ont pas encore été enregistrés.
     */
    @Transactional
    public Fiche annoncer(int id) {
        contrats.verrouiller(id);
        Contrat c = lire(id);
        Erreurs.INTROUVABLE.si(c.fournisseurId() == null);
        Erreurs.ETAT.si(c.etatId() == ETAT_RESILIE);
        Set<Integer> attributaires = attributions.attributions(c.appelOffresId()).stream().map(Attribution::fournisseurId)
                .collect(Collectors.toSet());
        attributaires.add(c.fournisseurId());
        List<Integer> nonRetenus = appelsOffres.fournisseursInvites(c.appelOffresId()).stream()
               .filter(f -> !attributaires.contains(f)).toList();
        contrats.noterAnnonce(id, horloge.maintenant());
        evenements.publishEvent(new AttributionAnnoncee(id, c.code(), c.appelOffresId(), c.fournisseurId(), nonRetenus));
        tracer(ActionJournal.VALIDATION, "Annonce de l'attribution du contrat", c.code());
        return obtenir(id);
    }

    /** Erreur 404 hors du périmètre de l'utilisateur connecté. */
    public Contrat lire(int id) {
        Contrat c = contrats.trouver(id).orElseThrow(Erreurs.INTROUVABLE::erreur);
        Erreurs.INTROUVABLE.si(!appelsOffres.accessibles().contains(c.appelOffresId()));
        return c;
    }

    private String titulaire(Contrat c) {
        return c.fournisseurId() == null ? null : resumes(List.of(c.fournisseurId())).get(c.fournisseurId()).raisonSociale();
    }

    private Contrat contratSigne(int id) {
        contrats.verrouiller(id);
        Contrat c = lire(id);
        Erreurs.ETAT.si(!signe(c));
        return c;
    }

    private boolean signe(Contrat c) {
        return c.etatId() == referentiels.etat(CategorieEtat.MARCHE, 1);
    }

    private void controler(int id, Saisie s) {
        Erreurs.DATE.si(s.dateSignature().isAfter(horloge.aujourdhui()));
        Erreurs.CODE_UTILISE.si(contrats.codeUtilise(s.code().strip(), id));
    }

    private List<LotDepouille> lots(Contrat c) {
        return suivi.lots(c.appelOffresId()).stream().filter(l -> l.marcheId() != null && l.marcheId() == c.id()).toList();
    }

    private List<LotAttribue> lotsAttribues(int appelOffresId) {
        Map<Integer, Attribution> attribues = attributions.attributions(appelOffresId).stream()
                .collect(Collectors.toMap(Attribution::lotId, a -> a));
        Map<Integer, Fournisseurs.Resume> resumes = resumes(attribues.values().stream().map(Attribution::fournisseurId).toList());
        return suivi.lots(appelOffresId).stream().filter(l -> l.marcheId() == null && attribues.containsKey(l.id())).map(l -> {
            Attribution a = attribues.get(l.id());
            Fournisseurs.Resume f = resumes.get(a.fournisseurId());
            return new LotAttribue(l.id(), l.code(), l.libelle(), f.id(), f.raisonSociale(), f.exclu(), a.note(),
                    a.phases().stream().map(PhaseAttribuee::montantHt).reduce(BigDecimal.ZERO, BigDecimal::add),
                    a.phases().stream().map(PhaseAttribuee::montantTtc).reduce(BigDecimal.ZERO, BigDecimal::add));
        }).toList();
    }

    private Map<Integer, Fournisseurs.Resume> resumes(List<Integer> ids) {
        return fournisseurs.resumes(ids).stream().collect(Collectors.toMap(Fournisseurs.Resume::id, f -> f));
    }

    private void tracer(ActionJournal action, String objet, String code) {
        journal.tracer(action, objet + " : " + code);
    }
}
