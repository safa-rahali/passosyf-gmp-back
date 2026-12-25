package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelOffresAnnule;
import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.AvisPublie;
import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.DossierPpm;
import com.xtensus.passosyf.gmp.appelsoffres.domain.ParametreAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.AppelOffresJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.CahierJdbc;
import com.xtensus.passosyf.gmp.commissions.Commissions;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Appels d'offres : création depuis un dossier PPM, affectations, publication, avis, annulation. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppelOffresService implements AppelsOffres {

    /** États écrits par identifiant dans l'ancien code : cahier et commission affectés, AO annulé. */
    private static final int ETAT_PRET = 2;
    private static final int ETAT_ANNULE = 4;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppelOffresJdbc appelsOffres;
    private final CahierJdbc cahiers;
    private final PerimetreService perimetre;
    private final DossiersPpm dossiers;
    private final Referentiels referentiels;
    private final Parametres parametres;
    private final Fournisseurs fournisseurs;
    private final Commissions commissions;
    private final ApplicationEventPublisher evenements;
    private final Journal journal;
    private final Horloge horloge;

    /**
     * @param modifiable données, lots et phases encore modifiables
     * @param publiable  pas encore publié ; les conditions sont vérifiées à la publication
     */
    public record Fiche(AppelOffres appelOffres, DossierPpm dossier, String cahier, String commission, boolean modifiable,
                        boolean publiable, boolean supprimable) {
    }

    @Override
    public List<Integer> accessibles() {
        return perimetre.appelsOffres();
    }

    @Override
    public void exigerAccessible(int appelOffresId) {
        Erreurs.INTROUVABLE.si(!accessibles().contains(appelOffresId));
    }

    @Override
    public Optional<Resume> trouver(int appelOffresId) {
        return appelsOffres.trouver(appelOffresId).map(ao -> new Resume(ao.id(), ao.code(), ao.intitule(), ao.objet(),
                ao.dateLimiteRemise(), dossier(ao).map(DossierPpm::typeMarcheId).orElse(null)));
    }

    @Override
    public List<Integer> fournisseursInvites(int appelOffresId) {
        return appelsOffres.fournisseurs(appelOffresId);
    }

    @Override
    public List<Avancement> avancements() {
        return lister().stream().map(ao -> new Avancement(ao.id(), ao.code(), ao.intitule(), ao.etatId(), ao.etat(), ao.etatId() == ETAT_ANNULE,
                ao.cahierId() != null, ao.commissionId() != null, ao.dateLimiteRemise(), ao.dateOuverturePlis())).toList();
    }

    @Override
    public int nombreCahiers() {
        return cahiers.lister().size();
    }

    public List<AppelOffres> lister() {
        Set<Integer> visibles = new HashSet<>(accessibles());
        return appelsOffres.lister().stream().filter(ao -> visibles.contains(ao.id())).toList();
    }

    public Fiche obtenir(int id) {
        AppelOffres ao = lire(id);
        return new Fiche(ao, dossier(ao).orElse(null),
                Optional.ofNullable(ao.cahierId()).flatMap(cahiers::trouver).map(c -> c.code()).orElse(null),
                Optional.ofNullable(ao.commissionId()).flatMap(commissions::intitule).orElse(null),
                modifiable(ao), modifiable(ao) && !publie(ao), supprimable(ao));
    }

    /** Dossiers PPM validés du périmètre, sans AO (Q7 : état et date sont des paramètres). */
    public List<DossierPpm> dossiersDisponibles() {
        List<Integer> utilises = appelsOffres.dossiersUtilises();
        return dossiers.valides(parametres.regle("ppm_etat_dossier_valide").intValue(), parametres.dateRegle("ppm_date_minimale"))
                .stream().filter(d -> perimetre.autoriteAccessible(d.autoriteId()) && !utilises.contains(d.id())).toList();
    }

    @Transactional
    public Fiche creer(int dossierPpmId, SaisieAppelOffres saisie) {
        Erreurs.DOSSIER.si(dossiersDisponibles().stream().noneMatch(d -> d.id() == dossierPpmId));
        controler(0, saisie);
        int id = appelsOffres.creer(saisie, dossierPpmId, referentiels.etat(CategorieEtat.APPEL_OFFRES, 1),
                parametres.modeleAppelOffres());
        tracer(ActionJournal.AJOUT, "Appel d'offres", saisie.code());
        return obtenir(id);
    }

    @Transactional
    public Fiche modifier(int id, SaisieAppelOffres saisie) {
        AppelOffres ao = modifiable(id);
        controler(id, saisie);
        Erreurs.NOMBRE_INFERIEUR.si(saisie.nombreLots() < ao.lotsSaisis());
        Erreurs.PUBLIE.si(publie(ao) && saisie.nombreLots() != ao.nombreLots());
        appelsOffres.modifier(id, saisie);
        tracer(ActionJournal.MODIFICATION, "Appel d'offres", saisie.code());
        return obtenir(id);
    }

    @Transactional
    public void supprimer(int id) {
        AppelOffres ao = lire(id);
        Erreurs.LIE.si(!supprimable(ao));
        appelsOffres.supprimer(id);
        tracer(ActionJournal.SUPPRESSION, "Appel d'offres", ao.code());
    }

    @Transactional
    public Fiche affecterCahier(int id, int cahierId) {
        AppelOffres ao = modifiable(id);
        Erreurs.DEJA_AFFECTE.si(ao.cahierId() != null);
        Erreurs.INTROUVABLE.si(cahiers.trouver(cahierId).isEmpty());
        appelsOffres.affecterCahier(id, cahierId);
        passerAPret(lire(id));
        tracer(ActionJournal.MODIFICATION, "Cahier des charges affecté à l'appel d'offres", ao.code());
        return obtenir(id);
    }

    @Transactional
    public Fiche affecterCommission(int id, int commissionId) {
        AppelOffres ao = modifiable(id);
        Erreurs.DEJA_AFFECTE.si(ao.commissionId() != null);
        Erreurs.COMMISSION_INCOMPLETE.si(!commissions.complete(commissionId));
        appelsOffres.affecterCommission(id, commissionId);
        passerAPret(lire(id));
        tracer(ActionJournal.MODIFICATION, "Commission affectée à l'appel d'offres", ao.code());
        return obtenir(id);
    }

    /** L'ancien code remettait à cet état un AO déjà publié, qui cessait alors de l'être. */
    private void passerAPret(AppelOffres ao) {
        if (ao.cahierId() != null && ao.commissionId() != null && premierEtat(ao)) {
            appelsOffres.changerEtat(ao.id(), ETAT_PRET);
        }
    }

    public List<Fournisseurs.Resume> fournisseurs(int id) {
        exigerAccessible(id);
        return fournisseurs.resumes(appelsOffres.fournisseurs(id));
    }

    /** Remplace la liste des fournisseurs invités. Un fournisseur en liste rouge ne peut pas y entrer (Q9). */
    @Transactional
    public List<Fournisseurs.Resume> inviter(int id, List<Integer> fournisseurIds) {
        AppelOffres ao = modifiable(id);
        Erreurs.CAHIER_MANQUANT.si(ao.cahierId() == null);
        Set<Integer> choisis = new LinkedHashSet<>(fournisseurIds);
        List<Integer> dejaInvites = appelsOffres.fournisseurs(id);
        for (Integer fournisseur : choisis) {
            Erreurs.INTROUVABLE.si(!fournisseurs.existe(fournisseur));
            Erreurs.FOURNISSEUR_EXCLU.si(!dejaInvites.contains(fournisseur)
                    && fournisseurs.exclu(fournisseur, horloge.aujourdhui()));
        }
        appelsOffres.remplacerFournisseurs(id, choisis);
        tracer(ActionJournal.MODIFICATION, "Fournisseurs invités à l'appel d'offres", ao.code());
        return fournisseurs(id);
    }

    @Transactional
    public Fiche publier(int id) {
        AppelOffres ao = modifiable(id);
        Erreurs.PUBLIE.si(publie(ao));
        Erreurs.CAHIER_MANQUANT.si(ao.cahierId() == null);
        Erreurs.LOTS_INCOMPLETS.si(!ao.lotsComplets());
        Erreurs.PHASES_INCOMPLETES.si(!ao.phasesCompletes());
        appelsOffres.changerEtat(id, etatPublie());
        tracer(ActionJournal.VALIDATION, "Publication de l'appel d'offres", ao.code());
        return obtenir(id);
    }

    @Transactional
    public Fiche enregistrerAvis(int id, String avis) {
        AppelOffres ao = modifiable(id);
        appelsOffres.enregistrerAvis(id, avis);
        evenements.publishEvent(new AvisPublie(id));
        tracer(ActionJournal.AJOUT, "Avis de l'appel d'offres", ao.code());
        return obtenir(id);
    }

    /** Même texte que l'ancienne application, avec une date lisible. */
    @Transactional
    public Fiche annuler(int id, LocalDate date, String raison, String description) {
        AppelOffres ao = modifiable(id);
        appelsOffres.annuler(id, ETAT_ANNULE, "(Date annulation : " + DATE.format(date) + ")(Raison : " + raison.strip()
                + ")(Description : " + description.strip() + ")");
        evenements.publishEvent(new AppelOffresAnnule(id));
        tracer(ActionJournal.MODIFICATION, "Annulation de l'appel d'offres", ao.code());
        return obtenir(id);
    }

    public List<ParametreAppelOffres> parametres(int id) {
        exigerAccessible(id);
        return appelsOffres.parametres(id);
    }

    @Transactional
    public ParametreAppelOffres modifierParametre(int id, int parametreId, BigDecimal valeur, String contenu) {
        AppelOffres ao = modifiable(id);
        Erreurs.PUBLIE.si(publie(ao));
        ParametreAppelOffres parametre = parametre(id, parametreId);
        Erreurs.REFERENCE.si(valeur != null && "%".equals(parametre.symbole()) && valeur.compareTo(BigDecimal.valueOf(100)) > 0);
        appelsOffres.modifierParametre(parametreId, valeur, contenu);
        tracer(ActionJournal.MODIFICATION, "Paramètre " + parametre.libelle() + " de l'appel d'offres", ao.code());
        return parametre(id, parametreId);
    }

    private ParametreAppelOffres parametre(int id, int parametreId) {
        return appelsOffres.parametres(id).stream().filter(p -> p.id() == parametreId).findFirst()
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    AppelOffres lire(int id) {
        exigerAccessible(id);
        return appelsOffres.trouver(id).orElseThrow(Erreurs.INTROUVABLE::erreur);
    }

    /** L'AO, s'il n'est ni annulé ni en dépouillement. */
    AppelOffres modifiable(int id) {
        AppelOffres ao = lire(id);
        Erreurs.FIGE.si(!modifiable(ao));
        return ao;
    }

    boolean publie(AppelOffres ao) {
        return ao.etatId() == etatPublie();
    }

    private static boolean modifiable(AppelOffres ao) {
        return ao.etatId() != ETAT_ANNULE && ao.etapeDepouillement() == AppelOffresJdbc.AVANT_DEPOUILLEMENT;
    }

    private boolean supprimable(AppelOffres ao) {
        return premierEtat(ao) && !appelsOffres.aDesElementsLies(ao.id());
    }

    private boolean premierEtat(AppelOffres ao) {
        return ao.etatId() == referentiels.etat(CategorieEtat.APPEL_OFFRES, 1);
    }

    private int etatPublie() {
        return referentiels.etat(CategorieEtat.APPEL_OFFRES, 3);
    }

    private Optional<DossierPpm> dossier(AppelOffres ao) {
        return Optional.ofNullable(ao.dossierPpmId()).flatMap(dossiers::trouver);
    }

    private void controler(int id, SaisieAppelOffres s) {
        Erreurs.DATES.si(s.dateLimiteRemise().isAfter(s.dateOuverturePlis()));
        Erreurs.CODE_UTILISE.si(appelsOffres.codeUtilise(s.code().strip(), id));
        Erreurs.REFERENCE.si(!referentiels.existe("natures", s.natureId())
                || !referentiels.existe("modes-reglement", s.modeReglementId()));
    }

    private void tracer(ActionJournal action, String objet, String code) {
        journal.tracer(action, objet + " : " + code);
    }
}
