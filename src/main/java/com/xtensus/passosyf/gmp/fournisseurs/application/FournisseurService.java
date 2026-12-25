package com.xtensus.passosyf.gmp.fournisseurs.application;

import com.xtensus.passosyf.gmp.fournisseurs.CompteFournisseurChange;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.fournisseurs.domain.Exclusion;
import com.xtensus.passosyf.gmp.fournisseurs.domain.IdentiteFournisseur;
import com.xtensus.passosyf.gmp.fournisseurs.domain.ResumeFournisseur;
import com.xtensus.passosyf.gmp.fournisseurs.infrastructure.ExclusionJdbc;
import com.xtensus.passosyf.gmp.fournisseurs.infrastructure.FournisseurJdbc;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fournisseurs, activation de leur compte et liste rouge. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FournisseurService implements Fournisseurs {

    private final FournisseurJdbc fournisseurs;
    private final ExclusionJdbc exclusions;
    private final Referentiels referentiels;
    private final Journal journal;
    private final ApplicationEventPublisher evenements;
    private final Horloge horloge;

    /** @param exclu en liste rouge aujourd'hui */
    public record Fiche(int id, boolean compteActif, boolean exclu, IdentiteFournisseur identite) {
    }

    @Override
    public int nombre() {
        return lister().size();
    }

    @Override
    public boolean existe(int id) {
        return fournisseurs.existe(id);
    }

    @Override
    public boolean exclu(int id, LocalDate date) {
        return fournisseurs.exclu(id, date);
    }

    @Override
    public List<Resume> resumes(Collection<Integer> ids) {
        return lister().stream().filter(f -> ids.contains(f.id())).map(FournisseurService::resume).toList();
    }

    @Override
    public List<Resume> parTypeMarche(int typeMarcheId) {
        return resumes(fournisseurs.parTypeMarche(typeMarcheId));
    }

    private static Resume resume(ResumeFournisseur f) {
        return new Resume(f.id(), f.raisonSociale(), f.email(), f.compteActif(), f.exclu());
    }

    public List<ResumeFournisseur> lister() {
        return fournisseurs.lister(horloge.aujourdhui());
    }

    public Fiche obtenir(int id) {
        IdentiteFournisseur identite = fournisseurs.trouver(id).orElseThrow(ErreursFournisseurs::introuvable);
        return new Fiche(id, fournisseurs.compteActif(id), fournisseurs.exclu(id, horloge.aujourdhui()), identite);
    }

    @Transactional
    public Fiche creer(IdentiteFournisseur identite) {
        controler(identite);
        int id = fournisseurs.creer(identite);
        tracer(ActionJournal.AJOUT, identite);
        return obtenir(id);
    }

    @Transactional
    public Fiche modifier(int id, IdentiteFournisseur identite) {
        obtenir(id);
        controler(identite);
        fournisseurs.modifier(id, identite);
        tracer(ActionJournal.MODIFICATION, identite);
        return obtenir(id);
    }

    @Transactional
    public Fiche changerCompte(int id, boolean actif) {
        Fiche fiche = obtenir(id);
        fournisseurs.changerCompte(id, actif);
        evenements.publishEvent(new CompteFournisseurChange(id, actif));
        journal.tracer(ActionJournal.MODIFICATION, (actif ? "Activation" : "Désactivation") + " du compte fournisseur : "
                + fiche.identite().raisonSociale());
        return obtenir(id);
    }

    @Transactional
    public void supprimer(int id) {
        Fiche fiche = obtenir(id);
        if (fournisseurs.utilise(id)) {
            throw ErreursFournisseurs.utilise();
        }
        fournisseurs.supprimer(id);
        tracer(ActionJournal.SUPPRESSION, fiche.identite());
    }

    public List<Exclusion> exclusions(int id) {
        obtenir(id);
        return exclusions.lister(id);
    }

    /** L'inscription, si elle concerne bien ce fournisseur. */
    public Exclusion exclusion(int id, int exclusionId) {
        return exclusions(id).stream().filter(e -> e.id() == exclusionId).findFirst()
                .orElseThrow(ErreursFournisseurs::introuvable);
    }

    @Transactional
    public void exclure(int id, Exclusion exclusion) {
        Fiche fiche = obtenir(id);
        controler(exclusion);
        exclusions.creer(id, exclusion);
        journal.tracer(ActionJournal.AJOUT, "Liste rouge : " + fiche.identite().raisonSociale());
    }

    @Transactional
    public void modifierExclusion(int id, Exclusion exclusion) {
        Fiche fiche = obtenir(id);
        controler(exclusion);
        if (exclusions.modifier(id, exclusion) == 0) {
            throw ErreursFournisseurs.introuvable();
        }
        journal.tracer(ActionJournal.MODIFICATION, "Liste rouge : " + fiche.identite().raisonSociale());
    }

    @Transactional
    public void supprimerExclusion(int id, int exclusionId) {
        Fiche fiche = obtenir(id);
        if (exclusions.aDesDocuments(exclusionId)) {
            throw ErreursFournisseurs.decisionJointe();
        }
        if (exclusions.supprimer(id, exclusionId) == 0) {
            throw ErreursFournisseurs.introuvable();
        }
        journal.tracer(ActionJournal.SUPPRESSION, "Liste rouge : " + fiche.identite().raisonSociale());
    }

    private void controler(IdentiteFournisseur f) {
        exiger("formes-juridiques", f.formeJuridiqueId(), "Forme juridique");
        f.typesMarche().forEach(type -> exiger("types-marche", type, "Type de marché"));
        if (!fournisseurs.adresseCoherente(f.paysId(), f.gouvernoratId(), f.villeId())) {
            throw ErreursFournisseurs.adresseIncoherente();
        }
    }

    private void controler(Exclusion e) {
        exiger("motifs-liste-rouge", e.motifId(), "Motif");
        if (e.fin() != null && e.fin().isBefore(e.debut())) {
            throw ErreursFournisseurs.periodeInvalide();
        }
    }

    private void exiger(String referentiel, int id, String champ) {
        if (!referentiels.existe(referentiel, id)) {
            throw ErreursFournisseurs.referenceInconnue(champ);
        }
    }

    private void tracer(ActionJournal action, IdentiteFournisseur f) {
        journal.tracer(action, "Fournisseur : " + f.raisonSociale());
    }
}
