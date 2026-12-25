package com.xtensus.passosyf.gmp.depouillement.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.Avancement;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.Critere;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.Dossier;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.LotDepouille;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.PhaseLot;
import com.xtensus.passosyf.gmp.commissions.Commissions;
import com.xtensus.passosyf.gmp.depouillement.Attributions;
import com.xtensus.passosyf.gmp.depouillement.domain.Classement;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Evaluation;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Ligne;
import com.xtensus.passosyf.gmp.depouillement.domain.Ordre;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.Decision;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.DocumentSoumission;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.LigneOffre;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.Note;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.Piece;
import com.xtensus.passosyf.gmp.depouillement.infrastructure.DepouillementJdbc.Soumission;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.montant.Montants;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dépouillement d'un appel d'offres, étape par étape, jusqu'à l'attribution de chaque lot. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepouillementService implements Attributions {

    /** Ordre de l'ancienne application, donné aussi aux dépouillements qu'elle a commencés. */
    private static final Ordre ORDRE_PAR_DEFAUT = Ordre.ATF;

    private final DepouillementJdbc donnees;
    private final SuiviDepouillement suivi;
    private final AppelsOffres appelsOffres;
    private final Fournisseurs fournisseurs;
    private final Commissions commissions;
    private final Referentiels referentiels;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;
    private final Horloge horloge;

    public enum Issue { ATTRIBUE, INFRUCTUEUX }

    /**
     * @param ouvrable dépouillement prêt à commencer
     * @param ecriture l'utilisateur peut dépouiller cet appel d'offres
     */
    public record Fiche(int id, String code, String intitule, String objet, LocalDate dateOuverturePlis, String etat,
                        EtapeDepouillement etape, Ordre ordre, boolean ouvrable, boolean ecriture, List<Critere> criteres,
                        List<Candidat> candidats, List<LotFiche> lots) {
    }

    /**
     * @param soumissionId vide tant que rien n'est reçu ni saisi
     * @param pieces       critères administratifs présents
     */
    public record Candidat(int fournisseurId, String raisonSociale, boolean exclu, Integer soumissionId, Evaluation administratif,
                           List<Integer> pieces, List<DocumentSoumission> documents) {
    }

    /** @param issue vide tant que le lot n'est pas décidé */
    public record LotFiche(LotDepouille lot, List<Offre> offres, Issue issue, Integer soumissionRetenue, String attributaire, String motif) {
    }

    /** @param aSaisir la commission peut saisir cette offre à l'étape en cours */
    public record Offre(int soumissionId, String raisonSociale, Map<Integer, Integer> notes, BigDecimal pourcentage,
                        Evaluation technique, List<Ligne> lignes, BigDecimal montantHt, BigDecimal montantTtc, boolean aSaisir) {
    }

    /** Montant proposé pour une phase. */
    public record Prix(int phaseId, BigDecimal montantHt, int tvaId) {
    }

    /** Données lues une fois par action. */
    private record Contexte(Dossier dossier, Ordre ordre, List<Soumission> soumissions, List<Note> notes, List<LigneOffre> lignes) {

        List<Critere> criteres(boolean administratif) {
            return dossier.criteres().stream().filter(c -> c.administratif() == administratif).toList();
        }

        LotDepouille lot(int id) {
            return dossier.lots().stream().filter(l -> l.id() == id).findFirst().orElseThrow(Erreurs.INTROUVABLE::erreur);
        }

        Classement classement(LotDepouille lot) {
            Map<String, Integer> parLibelle = new HashMap<>();
            criteres(false).forEach(c -> parLibelle.putIfAbsent(c.libelle(), c.id()));
            int bareme = criteres(false).stream().mapToInt(Critere::bareme).sum();
            Set<Integer> phases = lot.phases().stream().map(PhaseLot::id).collect(Collectors.toSet());
            return new Classement(soumissions.stream().filter(DepouillementService::acceptee).map(s -> new OffreLot(s.id(),
                    notes.stream().filter(n -> n.soumissionId() == s.id() && n.lotId() == lot.id() && parLibelle.containsKey(n.critere()))
                            .collect(Collectors.toMap(n -> parLibelle.get(n.critere()), n -> new BigDecimal(n.note()).intValue(), (a, b) -> b)),
                    bareme, lot.seuil() == null ? BigDecimal.ZERO : lot.seuil(),
                    lignes.stream().filter(l -> l.soumissionId() == s.id() && phases.contains(l.phaseId()))
                            .map(l -> new Ligne(l.phaseId(), l.tvaId(), l.montantHt(), l.montantTtc())).toList())).toList());
        }

        boolean aSaisir(LotDepouille lot, Classement classement, OffreLot offre) {
            return switch (dossier.etape()) {
                case TECHNIQUE -> !lot.techniqueClos() && (ordre == Ordre.ATF || classement.aNoter(offre));
                case FINANCIER -> !lot.financierClos() && (ordre == Ordre.AFT || offre.technique() == Evaluation.RETENUE);
                default -> false;
            };
        }
    }

    public List<Avancement> lister() {
        return suivi.suivis();
    }

    public Fiche obtenir(int id) {
        Contexte c = contexte(id);
        Dossier d = c.dossier();
        Map<Integer, Soumission> parFournisseur = c.soumissions().stream()
                .collect(Collectors.toMap(Soumission::fournisseurId, s -> s, (premiere, _) -> premiere));
        Set<Integer> ids = new HashSet<>(appelsOffres.fournisseursInvites(id));
        ids.addAll(parFournisseur.keySet());
        List<Fournisseurs.Resume> resumes = fournisseurs.resumes(List.copyOf(ids)).stream()
                .sorted(Comparator.comparing(Fournisseurs.Resume::raisonSociale, String.CASE_INSENSITIVE_ORDER)).toList();
        List<Piece> pieces = donnees.pieces(id);
        List<DocumentSoumission> documents = donnees.documents(id).stream().filter(doc -> visible(doc, d, c.ordre())).toList();
        List<Candidat> candidats = resumes.stream().map(f -> {
            Soumission s = parFournisseur.get(f.id());
            Set<String> presentes = s == null ? Set.of()
                    : pieces.stream().filter(p -> p.soumissionId() == s.id()).map(Piece::critere).collect(Collectors.toSet());
            return new Candidat(f.id(), f.raisonSociale(), f.exclu(), s == null ? null : s.id(), administratif(s, d.etape()),
                    c.criteres(true).stream().filter(k -> presentes.contains(k.libelle())).map(Critere::id).toList(),
                    s == null ? List.of() : documents.stream().filter(doc -> doc.soumissionId() == s.id()).toList());
        }).toList();
        Map<Integer, String> noms = resumes.stream().filter(f -> parFournisseur.containsKey(f.id()))
                .collect(Collectors.toMap(f -> parFournisseur.get(f.id()).id(), Fournisseurs.Resume::raisonSociale));
        Map<Integer, Decision> decisions = donnees.decisions(id).stream().collect(Collectors.toMap(Decision::lotId, x -> x));
        boolean ecriture = autorise(d);
        List<LotFiche> lots = d.lots().stream().map(lot -> {
            Classement classement = c.classement(lot);
            Decision decision = decisions.get(lot.id());
            return new LotFiche(lot, classement.offres().stream().map(o -> new Offre(o.soumissionId(), noms.get(o.soumissionId()), o.notes(),
                            o.pourcentage(), o.technique(), o.lignes(), o.montantHt(), o.montantTtc(),
                            ecriture && c.aSaisir(lot, classement, o))).toList(),
                    decision == null ? null : decision.soumissionId() == null ? Issue.INFRUCTUEUX : Issue.ATTRIBUE,
                    decision == null ? null : decision.soumissionId(),
                    decision == null || decision.soumissionId() == null ? null : noms.get(decision.soumissionId()),
                    decision == null ? null : decision.motif());
        }).toList();
        return new Fiche(id, d.code(), d.intitule(), d.objet(), d.dateOuverturePlis(), d.etat(), d.etape(), c.ordre(),
                d.publie() && d.complet() && d.etape() == EtapeDepouillement.AVANT, ecriture, d.criteres(), candidats, lots);
    }

    @Override
    public List<Attribution> attributions(int id) {
        Contexte c = contexte(id);
        Map<Integer, Integer> fournisseurParSoumission = c.soumissions().stream()
                .collect(Collectors.toMap(Soumission::id, Soumission::fournisseurId));
        return donnees.decisions(id).stream().filter(d -> d.soumissionId() != null).map(d -> {
            Optional<OffreLot> offre = c.classement(c.lot(d.lotId())).offres().stream()
                    .filter(o -> o.soumissionId() == d.soumissionId()).findFirst();
            return new Attribution(d.lotId(), fournisseurParSoumission.get(d.soumissionId()), offre.map(OffreLot::pourcentage).orElse(null),
                    offre.map(OffreLot::lignes).orElse(List.of()).stream()
                            .map(l -> new PhaseAttribuee(l.phaseId(), l.tvaId(), l.montantHt(), l.montantTtc())).toList());
        }).toList();
    }

    @Transactional
    public Fiche ouvrir(int id, Ordre ordre) {
        suivi.verrouiller(id);
        Dossier d = suivi.dossier(id);
        exigerCommission(d);
        Erreurs.NON_PUBLIE.si(!d.publie() || d.etape() != EtapeDepouillement.AVANT);
        Erreurs.INCOMPLET.si(!d.complet());
        donnees.ouvrir(id, ordre, horloge.maintenant(), utilisateur.identifiant());
        suivi.ouvrir(id);
        tracer(ActionJournal.VALIDATION, "Ouverture du dépouillement", d);
        return obtenir(id);
    }

    /** Pièces présentes dans le dossier d'un fournisseur : il est accepté si aucune ne manque (R6). */
    @Transactional
    public Fiche examinerPieces(int id, int fournisseurId, List<Integer> critereIds) {
        Contexte c = contexteDeSaisie(id, EtapeDepouillement.ADMINISTRATIF);
        Optional<Soumission> existante = c.soumissions().stream().filter(s -> s.fournisseurId() == fournisseurId).findFirst();
        Fournisseurs.Resume fournisseur = fournisseurs.resumes(List.of(fournisseurId)).stream().findFirst()
                .filter(_ -> existante.isPresent() || appelsOffres.fournisseursInvites(id).contains(fournisseurId))
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
        Erreurs.EXCLU.si(fournisseurs.exclu(fournisseurId, horloge.aujourdhui()));
        List<Critere> exigees = c.criteres(true);
        Set<Integer> presentes = new HashSet<>(critereIds);
        Erreurs.CRITERE.si(!exigees.stream().map(Critere::id).collect(Collectors.toSet()).containsAll(presentes));
        int soumission = existante.map(Soumission::id).orElseGet(() -> donnees.creerSoumission(id, fournisseurId,
                "Soumission_" + c.dossier().code() + "_" + fournisseur.raisonSociale()));
        donnees.remplacerPieces(soumission, exigees.stream().filter(k -> presentes.contains(k.id())).map(Critere::libelle).toList(),
                presentes.size() == exigees.size());
        tracer(ActionJournal.MODIFICATION, "Dossier administratif de " + fournisseur.raisonSociale(), c.dossier());
        return obtenir(id);
    }

    /** Un fournisseur sans dossier examiné est écarté de la suite. */
    @Transactional
    public Fiche validerPieces(int id) {
        Contexte c = contexteDeSaisie(id, EtapeDepouillement.ADMINISTRATIF);
        suivi.terminer(id, EtapeDepouillement.ADMINISTRATIF);
        if (c.soumissions().stream().noneMatch(DepouillementService::acceptee)) {
            for (LotDepouille lot : c.dossier().lots()) {
                declarerInfructueux(lot);
            }
            suivi.conclure(id, true);
        } else {
            suivi.commencer(id, c.ordre().deuxieme());
        }
        tracer(ActionJournal.VALIDATION, "Examen administratif", c.dossier());
        return obtenir(id);
    }

    /** @param notes note par critère technique ; vide pour retirer l'évaluation */
    @Transactional
    public Fiche noter(int id, int lotId, int soumissionId, Map<Integer, Integer> notes) {
        Contexte c = contexteDeSaisie(id, EtapeDepouillement.TECHNIQUE);
        LotDepouille lot = c.lot(lotId);
        OffreLot offre = offreASaisir(c, lot, soumissionId);
        List<Critere> criteres = notes.isEmpty() ? List.of() : c.criteres(false);
        Erreurs.BAREME.si(offre.baremeTotal() == 0);
        Erreurs.NOTES.si(notes.size() != criteres.size() || criteres.stream().anyMatch(k -> notes.get(k.id()) == null
                || notes.get(k.id()) < 0 || notes.get(k.id()) > k.bareme()));
        OffreLot notee = new OffreLot(soumissionId, notes, offre.baremeTotal(), offre.seuil(), offre.lignes());
        int fournisseur = c.soumissions().stream().filter(s -> s.id() == soumissionId).findFirst().orElseThrow().fournisseurId();
        donnees.remplacerNotes(id, lotId, fournisseur, notee, criteres.stream().map(Critere::libelle).toList(),
                criteres.stream().map(k -> notes.get(k.id())).toList());
        // L'état hérité vaut pour toute la soumission : elle reste retenue tant qu'un lot la retient.
        donnees.noterEtatTechnique(soumissionId, notee.technique() == Evaluation.RETENUE || c.dossier().lots().stream()
                .filter(l -> l.id() != lotId).flatMap(l -> c.classement(l).offres().stream())
                .anyMatch(o -> o.soumissionId() == soumissionId && o.technique() == Evaluation.RETENUE));
        tracer(ActionJournal.MODIFICATION, "Note technique, lot " + lot.code(), c.dossier());
        return obtenir(id);
    }

    /** @param prix un montant par phase du lot ; vide pour retirer l'offre */
    @Transactional
    public Fiche chiffrer(int id, int lotId, int soumissionId, List<Prix> prix) {
        Contexte c = contexteDeSaisie(id, EtapeDepouillement.FINANCIER);
        LotDepouille lot = c.lot(lotId);
        OffreLot offre = offreASaisir(c, lot, soumissionId);
        List<Integer> phases = lot.phases().stream().map(PhaseLot::id).sorted().toList();
        Erreurs.PHASES.si(!prix.isEmpty() && !prix.stream().map(Prix::phaseId).sorted().toList().equals(phases));
        List<Ligne> lignes = new ArrayList<>();
        for (Prix p : prix) {
            Erreurs.PHASES.si(p.montantHt().signum() <= 0);
            BigDecimal taux = referentiels.tauxTva(p.tvaId()).orElseThrow(Erreurs.PHASES::erreur);
            lignes.add(new Ligne(p.phaseId(), p.tvaId(), p.montantHt(), Montants.ttc(p.montantHt(), taux)));
        }
        donnees.remplacerOffre(id, lotId, new OffreLot(soumissionId, offre.notes(), offre.baremeTotal(), offre.seuil(), lignes));
        donnees.noterEtatFinancier(soumissionId, !lignes.isEmpty() || c.dossier().lots().stream().filter(l -> l.id() != lotId)
                .flatMap(l -> c.classement(l).offres().stream()).anyMatch(o -> o.soumissionId() == soumissionId && o.chiffree()));
        tracer(ActionJournal.MODIFICATION, "Offre financière, lot " + lot.code(), c.dossier());
        return obtenir(id);
    }

    /**
     * Valide l'évaluation en cours d'un lot. La dernière attribue le lot, ou le déclare infructueux.
     *
     * @param soumissionId offre choisie par la commission entre des offres au même montant
     */
    @Transactional
    public Fiche validerLot(int id, int lotId, Integer soumissionId, String motif) {
        suivi.verrouiller(id);
        Contexte c = contexte(id);
        Dossier d = c.dossier();
        exigerCommission(d);
        EtapeDepouillement etape = d.etape();
        Erreurs.ETAPE.si(etape != EtapeDepouillement.TECHNIQUE && etape != EtapeDepouillement.FINANCIER);
        LotDepouille lot = c.lot(lotId);
        Erreurs.LOT_CLOS.si(clos(lot, etape));
        Classement classement = c.classement(lot);
        if (etape == c.ordre().derniere()) {
            Erreurs.RESTE.si(etape == EtapeDepouillement.TECHNIQUE && classement.offres().stream()
                    .anyMatch(o -> o.technique() == Evaluation.A_EVALUER && classement.aNoter(o)));
            attribuer(lot, classement.gagnantes(), soumissionId, motif);
            suivi.cloreLot(lotId, etape);
        } else if (classement.offres().stream().noneMatch(o -> etape == EtapeDepouillement.TECHNIQUE
                ? o.technique() == Evaluation.RETENUE : o.chiffree())) {
            declarerInfructueux(lot);
        } else {
            suivi.cloreLot(lotId, etape);
        }
        tracer(ActionJournal.VALIDATION, "Évaluation, lot " + lot.code(), d);
        passerALaSuite(id, etape, c.ordre());
        return obtenir(id);
    }

    private void passerALaSuite(int id, EtapeDepouillement etape, Ordre ordre) {
        List<LotDepouille> lots = suivi.dossier(id).lots();
        if (!lots.stream().allMatch(l -> clos(l, etape))) {
            return;
        }
        suivi.terminer(id, etape);
        if (lots.stream().allMatch(l -> clos(l, ordre.derniere()))) {
            suivi.conclure(id, donnees.decisions(id).stream().allMatch(x -> x.soumissionId() == null));
        } else {
            suivi.commencer(id, ordre.derniere());
        }
    }

    private void attribuer(LotDepouille lot, List<OffreLot> gagnantes, Integer soumissionId, String motif) {
        Optional<OffreLot> choisie = gagnantes.stream().findFirst();
        boolean egalite = gagnantes.size() > 1;
        if (egalite) {
            choisie = gagnantes.stream().filter(o -> soumissionId != null && o.soumissionId() == soumissionId).findFirst();
            Erreurs.EGALITE.si(choisie.isEmpty() || motif == null || motif.isBlank());
        }
        donnees.decider(lot.id(), choisie, egalite ? motif.strip() : null, horloge.maintenant(), utilisateur.identifiant());
    }

    private void declarerInfructueux(LotDepouille lot) {
        donnees.decider(lot.id(), Optional.empty(), null, horloge.maintenant(), utilisateur.identifiant());
        suivi.cloreLot(lot.id(), EtapeDepouillement.TECHNIQUE);
        suivi.cloreLot(lot.id(), EtapeDepouillement.FINANCIER);
    }

    private static OffreLot offreASaisir(Contexte c, LotDepouille lot, int soumissionId) {
        Erreurs.LOT_CLOS.si(clos(lot, c.dossier().etape()));
        Classement classement = c.classement(lot);
        OffreLot offre = classement.offres().stream().filter(o -> o.soumissionId() == soumissionId).findFirst()
                .orElseThrow(Erreurs.INTROUVABLE::erreur);
        Erreurs.NON_EVALUABLE.si(!c.aSaisir(lot, classement, offre));
        return offre;
    }

    private Contexte contexteDeSaisie(int id, EtapeDepouillement etape) {
        suivi.verrouiller(id);
        Contexte c = contexte(id);
        exigerCommission(c.dossier());
        Erreurs.ETAPE.si(c.dossier().etape() != etape);
        return c;
    }

    private Contexte contexte(int id) {
        return new Contexte(suivi.dossier(id), donnees.ordre(id).orElse(ORDRE_PAR_DEFAUT), donnees.soumissions(id), donnees.notes(id),
                donnees.lignes(id));
    }

    private void exigerCommission(Dossier d) {
        Erreurs.COMMISSION.si(!autorise(d));
    }

    private boolean autorise(Dossier d) {
        return utilisateur.aRole(Roles.ADMIN) || utilisateur.aRole(Roles.COMMISSION) && d.commissionId() != null
                && commissions.commissionsDeLUtilisateur().contains(d.commissionId());
    }

    /** Les pièces techniques et financières ne se montrent qu'à partir de leur étape. */
    private static boolean visible(DocumentSoumission document, Dossier d, Ordre ordre) {
        if (d.etape() == EtapeDepouillement.TERMINE) {
            return true;
        }
        List<EtapeDepouillement> atteintes = Stream.of(EtapeDepouillement.ADMINISTRATIF, ordre.deuxieme(), ordre.derniere()).toList();
        EtapeDepouillement etape = switch (document.type()) {
            case 1 -> EtapeDepouillement.ADMINISTRATIF;
            case 2 -> EtapeDepouillement.TECHNIQUE;
            default -> EtapeDepouillement.FINANCIER;
        };
        return atteintes.indexOf(etape) <= atteintes.indexOf(d.etape());
    }

    private static boolean clos(LotDepouille lot, EtapeDepouillement etape) {
        return etape == EtapeDepouillement.TECHNIQUE ? lot.techniqueClos() : lot.financierClos();
    }

    private static boolean acceptee(Soumission soumission) {
        return "ok".equals(soumission.administratif());
    }

    /** Un dossier non examiné est écarté dès que l'examen administratif est validé. */
    private static Evaluation administratif(Soumission soumission, EtapeDepouillement etape) {
        if (soumission != null && acceptee(soumission)) {
            return Evaluation.RETENUE;
        }
        boolean enCours = etape == EtapeDepouillement.AVANT || etape == EtapeDepouillement.ADMINISTRATIF;
        return enCours && (soumission == null || soumission.administratif() == null) ? Evaluation.A_EVALUER : Evaluation.ELIMINEE;
    }

    private void tracer(ActionJournal action, String objet, Dossier d) {
        journal.tracer(action, objet + " : " + d.code());
    }
}
