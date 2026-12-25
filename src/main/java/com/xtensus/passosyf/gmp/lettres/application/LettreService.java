package com.xtensus.passosyf.gmp.lettres.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.Marches.Marche;
import com.xtensus.passosyf.gmp.depouillement.Candidatures;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.lettres.RelanceEmise;
import com.xtensus.passosyf.gmp.lettres.domain.Lettre;
import com.xtensus.passosyf.gmp.lettres.domain.Modele;
import com.xtensus.passosyf.gmp.lettres.domain.TypeLettre;
import com.xtensus.passosyf.gmp.lettres.infrastructure.LettreJdbc;
import com.xtensus.passosyf.gmp.parametrage.Parametres;
import com.xtensus.passosyf.gmp.shared.edition.Formats;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lettres aux fournisseurs, dans le périmètre des appels d'offres de l'utilisateur connecté. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LettreService {

    private static final Map<TypeLettre, List<String>> LECTEURS = Map.of(
            TypeLettre.ACCEPTATION, List.of(Roles.ADMIN, Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI, Roles.FINANCIER, Roles.LECTEUR),
            TypeLettre.RELANCE, List.of(Roles.ADMIN, Roles.GESTIONNAIRE_AO, Roles.COMMISSION, Roles.LECTEUR));

    private final LettreJdbc lettres;
    private final AppelsOffres appelsOffres;
    private final Fournisseurs fournisseurs;
    private final Candidatures candidatures;
    private final Marches marches;
    private final Parametres parametres;
    private final UtilisateurCourant utilisateur;
    private final ApplicationEventPublisher evenements;
    private final Journal journal;
    private final Horloge horloge;

    public List<Lettre> lister() {
        Map<Integer, String> codes = appelsOffres.avancements().stream()
                .collect(Collectors.toMap(AppelsOffres.Avancement::id, AppelsOffres.Avancement::code));
        return lettres.lister(Stream.of(TypeLettre.values()).filter(this::visible).toList()).stream()
                .filter(l -> codes.containsKey(l.appelOffresId())).map(l -> avecCode(l, codes.get(l.appelOffresId()))).toList();
    }

    public Lettre obtenir(int id) {
        Lettre l = lettres.trouver(id).filter(x -> visible(x.type())).orElseThrow(Erreurs.INTROUVABLE::erreur);
        Erreurs.INTROUVABLE.si(!appelsOffres.accessibles().contains(l.appelOffresId()));
        return avecCode(l, appelsOffres.trouver(l.appelOffresId()).orElseThrow(Erreurs.INTROUVABLE::erreur).code());
    }

    /** Lettre au titulaire d'un contrat. */
    @Transactional
    public Lettre accepter(int contratId) {
        Marche m = marches.lire(contratId);
        Erreurs.RESILIE.si(m.resilie());
        Erreurs.SANS_TITULAIRE.si(m.titulaireId() == null);
        String unite = parametres.texte("unite_montant_sources_financement").map(u -> " " + u).orElse("");
        return etablir(TypeLettre.ACCEPTATION, m.appelOffresId(), contratId, m.titulaireId(), null, Map.of(
                "code_contrat", texte(m.code()), "objet_contrat", texte(m.objet()), "montant_ttc", Formats.montant(m.montantTtc()) + unite,
                "date_signature", Formats.date(m.dateSignature())));
    }

    /** Lettre à un fournisseur dont le dossier administratif est incomplet, doublée d'un e-mail. */
    @Transactional
    public Lettre relancer(int appelOffresId, int fournisseurId) {
        List<String> pieces = candidatures.piecesARelancer(appelOffresId, fournisseurId);
        int delai = parametres.valeur("nombre_Heures").filter(v -> v.signum() > 0).map(BigDecimal::intValue).orElseThrow(Erreurs.DELAI::erreur);
        Lettre l = etablir(TypeLettre.RELANCE, appelOffresId, null, fournisseurId, delai, Map.of(
                "pieces", pieces.stream().map(p -> "- " + p).collect(Collectors.joining("\n")), "delai", String.valueOf(delai)));
        evenements.publishEvent(new RelanceEmise(l.id(), appelOffresId, fournisseurId, pieces, delai));
        return l;
    }

    public List<Modele> modeles() {
        return lettres.modeles();
    }

    @Transactional
    public Modele modifier(Modele saisi) {
        Modele m = new Modele(saisi.type(), saisi.objet().strip(), saisi.corps().strip());
        Erreurs.REPERE.si(!m.type().accepte(m.objet()) || !m.type().accepte(m.corps()));
        lettres.modifier(m);
        journal.tracer(ActionJournal.MODIFICATION, "Modèle : " + m.type().getLibelle());
        return m;
    }

    private Lettre etablir(TypeLettre type, int appelOffresId, Integer contratId, int fournisseurId, Integer delai, Map<String, String> propres) {
        AppelsOffres.Resume ao = appelsOffres.trouver(appelOffresId).orElseThrow(Erreurs.INTROUVABLE::erreur);
        String destinataire = fournisseurs.resumes(List.of(fournisseurId)).getFirst().raisonSociale();
        Map<String, String> valeurs = new HashMap<>(propres);
        valeurs.put("organisme", parametres.texte("Nom_Societe").orElse(""));
        valeurs.put("fournisseur", destinataire);
        valeurs.put("code_ao", texte(ao.code()));
        valeurs.put("objet_ao", texte(ao.objet()));
        Modele modele = lettres.modeles().stream().filter(m -> m.type() == type).findFirst().orElseThrow();
        int id = lettres.creer(new Lettre(0, type, appelOffresId, ao.code(), contratId, fournisseurId, destinataire,
                TypeLettre.remplir(modele.objet(), valeurs), TypeLettre.remplir(modele.corps(), valeurs), delai, horloge.maintenant(),
                utilisateur.identifiant()));
        Lettre l = avecCode(lettres.trouver(id).orElseThrow(), ao.code());
        journal.tracer(ActionJournal.AJOUT, type.getLibelle() + " " + l.reference() + " : " + ao.code());
        return l;
    }

    private boolean visible(TypeLettre type) {
        return LECTEURS.get(type).stream().anyMatch(utilisateur::aRole);
    }

    private static Lettre avecCode(Lettre l, String code) {
        return new Lettre(l.id(), l.type(), l.appelOffresId(), code, l.contratId(), l.fournisseurId(), l.destinataire(), l.objet(), l.corps(),
                l.delaiHeures(), l.creeeLe(), l.creeePar());
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
