package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.AppelOffresJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.PerimetreJdbc;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.PerimetreJdbc.Autorite;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.PerimetreJdbc.Perimetre;
import com.xtensus.passosyf.gmp.commissions.Commissions;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Périmètre de l'utilisateur connecté : tout pour l'administrateur, sinon les AO des autorités qui lui
 * sont attribuées ; un membre de commission voit ceux de ses commissions. Sans attribution, rien.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerimetreService {

    private static final List<String> ROLES_PAR_AUTORITE =
            List.of(Roles.GESTIONNAIRE_AO, Roles.GESTIONNAIRE_CONTRAT, Roles.SUIVI, Roles.FINANCIER, Roles.LECTEUR);

    private final AppelOffresJdbc appelsOffres;
    private final PerimetreJdbc perimetres;
    private final Commissions commissions;
    private final UtilisateurCourant utilisateur;
    private final Journal journal;

    List<Integer> appelsOffres() {
        return utilisateur.aRole(Roles.ADMIN) ? appelsOffres.tous()
                : appelsOffres.duPerimetre(autoritesDeLUtilisateur(),
                        utilisateur.aRole(Roles.COMMISSION) ? commissions.commissionsDeLUtilisateur() : List.of());
    }

    boolean autoriteAccessible(int autoriteId) {
        return utilisateur.aRole(Roles.ADMIN) || autoritesDeLUtilisateur().contains(autoriteId);
    }

    private List<Integer> autoritesDeLUtilisateur() {
        return ROLES_PAR_AUTORITE.stream().anyMatch(utilisateur::aRole)
                ? perimetres.autorites(utilisateur.identifiant()) : List.of();
    }

    public List<Autorite> autorites() {
        return perimetres.autorites();
    }

    public List<Perimetre> lister() {
        return perimetres.lister();
    }

    @Transactional
    public void creer(String identifiant, int autoriteId) {
        controler(0, identifiant, autoriteId);
        perimetres.creer(identifiant, autoriteId);
        journal.tracer(ActionJournal.AJOUT, "Périmètre : " + identifiant);
    }

    @Transactional
    public void modifier(int id, String identifiant, int autoriteId) {
        controler(id, identifiant, autoriteId);
        Erreurs.INTROUVABLE.si(perimetres.lister().stream().noneMatch(p -> p.id() == id));
        perimetres.modifier(id, identifiant, autoriteId);
        journal.tracer(ActionJournal.MODIFICATION, "Périmètre : " + identifiant);
    }

    @Transactional
    public void supprimer(int id) {
        Erreurs.INTROUVABLE.si(perimetres.supprimer(id) == 0);
        journal.tracer(ActionJournal.SUPPRESSION, "Périmètre " + id);
    }

    private void controler(int id, String identifiant, int autoriteId) {
        Erreurs.REFERENCE.si(perimetres.autorites().stream().noneMatch(a -> a.id() == autoriteId));
        Erreurs.PERIMETRE_EXISTANT.si(perimetres.lister().stream().anyMatch(p -> p.id() != id
                && p.autoriteId() == autoriteId && p.identifiant().equalsIgnoreCase(identifiant)));
    }
}
