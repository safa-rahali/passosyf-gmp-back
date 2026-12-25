package com.xtensus.passosyf.gmp.commissions.application;

import com.xtensus.passosyf.gmp.commissions.Commissions;
import com.xtensus.passosyf.gmp.commissions.domain.Commission;
import com.xtensus.passosyf.gmp.commissions.domain.Personne;
import com.xtensus.passosyf.gmp.commissions.infrastructure.CommissionJdbc;
import com.xtensus.passosyf.gmp.parametrage.CategorieEtat;
import com.xtensus.passosyf.gmp.parametrage.Referentiels;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Commissions. Un utilisateur qui n'a que le rôle {@code GMP_COMMISSION} voit seulement celles où il
 * siège : son compte est reconnu par l'identifiant de connexion de la personne.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommissionService implements Commissions {

    private final CommissionJdbc commissions;
    private final Referentiels referentiels;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;
    private final Horloge horloge;

    public record Fiche(Commission commission, Personne president, List<Personne> membres) {
    }

    @Override
    public int nombre() {
        return commissions.lister().size();
    }

    @Override
    public boolean complete(int commissionId) {
        return commissions.trouver(commissionId).map(Commission::complete).orElse(false);
    }

    @Override
    public Optional<String> intitule(int commissionId) {
        return commissions.trouver(commissionId).map(Commission::intitule);
    }

    @Override
    public List<Integer> commissionsDeLUtilisateur() {
        return commissions.commissionsDe(utilisateur.identifiant());
    }

    public List<Commission> lister() {
        if (voitTout()) {
            return commissions.lister();
        }
        Set<Integer> siennes = new HashSet<>(commissionsDeLUtilisateur());
        return commissions.lister().stream().filter(c -> siennes.contains(c.id())).toList();
    }

    public Fiche obtenir(int id) {
        Commission commission = trouver(id);
        Personne president = commission.presidentId() == null ? null
                : commissions.personne(commission.presidentId()).orElse(null);
        return new Fiche(commission, president, commissions.membres(id));
    }

    @Transactional
    public Fiche creer(String intitule, String objet, int nombreMembres) {
        int id = commissions.creer(intitule.strip(), objet.strip(), nombreMembres, horloge.maintenant(),
                referentiels.etat(CategorieEtat.COMMISSION, 1));
        journal.tracer(ActionJournal.AJOUT, "Commission : " + intitule.strip());
        return obtenir(id);
    }

    @Transactional
    public Fiche modifier(int id, String intitule, String objet, int nombreMembres) {
        Commission commission = trouver(id);
        if (nombreMembres != commission.nombreMembres()) {
            exigerLibre(commission);
        }
        commissions.modifier(id, intitule.strip(), objet.strip(), nombreMembres);
        journal.tracer(ActionJournal.MODIFICATION, "Commission : " + intitule.strip());
        return obtenir(id);
    }

    /** Remplace le président et les membres en une seule fois : l'effectif prévu doit être atteint. */
    @Transactional
    public Fiche composer(int id, int presidentId, List<Integer> membres) {
        Commission commission = trouver(id);
        exigerLibre(commission);
        long differents = Stream.concat(Stream.of(presidentId), membres.stream()).distinct().count();
        if (membres.size() != commission.nombreMembres() - 1 || differents != commission.nombreMembres()) {
            throw ErreursCommissions.effectif(commission.nombreMembres());
        }
        Stream.concat(Stream.of(presidentId), membres.stream())
                .forEach(p -> commissions.personne(p).orElseThrow(ErreursCommissions::introuvable));
        commissions.composer(id, presidentId, membres);
        journal.tracer(ActionJournal.MODIFICATION, "Composition de la commission : " + commission.intitule());
        return obtenir(id);
    }

    @Transactional
    public void supprimer(int id) {
        Commission commission = trouver(id);
        exigerLibre(commission);
        commissions.supprimer(id);
        journal.tracer(ActionJournal.SUPPRESSION, "Commission : " + commission.intitule());
    }

    public List<Personne> personnes() {
        return commissions.personnes();
    }

    @Transactional
    public void creerPersonne(Personne personne) {
        if (commissions.personne(personne.id()).isPresent()) {
            throw ErreursCommissions.matriculeExistant();
        }
        exigerIdentifiantLibre(personne);
        commissions.creerPersonne(personne);
        tracer(ActionJournal.AJOUT, personne);
    }

    @Transactional
    public void modifierPersonne(Personne personne) {
        commissions.personne(personne.id()).orElseThrow(ErreursCommissions::introuvable);
        exigerIdentifiantLibre(personne);
        commissions.modifierPersonne(personne);
        tracer(ActionJournal.MODIFICATION, personne);
    }

    @Transactional
    public void supprimerPersonne(int id) {
        Personne personne = commissions.personne(id).orElseThrow(ErreursCommissions::introuvable);
        if (commissions.siege(id)) {
            throw ErreursCommissions.siege();
        }
        commissions.supprimerPersonne(id);
        tracer(ActionJournal.SUPPRESSION, personne);
    }

    /** Hors périmètre, une commission est introuvable. */
    private Commission trouver(int id) {
        if (!voitTout() && !commissionsDeLUtilisateur().contains(id)) {
            throw ErreursCommissions.introuvable();
        }
        return commissions.trouver(id).orElseThrow(ErreursCommissions::introuvable);
    }

    private boolean voitTout() {
        return utilisateur.aRole(Roles.ADMIN) || utilisateur.aRole(Roles.GESTIONNAIRE_AO) || utilisateur.aRole(Roles.LECTEUR);
    }

    private static void exigerLibre(Commission commission) {
        if (commission.nombreAppelsOffres() > 0) {
            throw ErreursCommissions.affectee();
        }
    }

    /** Un compte ne correspond qu'à une personne : sinon son périmètre serait celui de plusieurs. */
    private void exigerIdentifiantLibre(Personne personne) {
        String identifiant = personne.identifiant();
        if (identifiant != null && commissions.personnes().stream()
                .anyMatch(p -> p.id() != personne.id() && identifiant.equalsIgnoreCase(p.identifiant()))) {
            throw ErreursCommissions.identifiantExistant();
        }
    }

    private void tracer(ActionJournal action, Personne p) {
        journal.tracer(action, "Personne : " + p.prenom() + " " + p.nom());
    }
}
