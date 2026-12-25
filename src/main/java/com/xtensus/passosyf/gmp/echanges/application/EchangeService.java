package com.xtensus.passosyf.gmp.echanges.application;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Documents.Depot;
import com.xtensus.passosyf.gmp.documents.Documents.DocumentJoint;
import com.xtensus.passosyf.gmp.documents.Documents.Fichier;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.echanges.ClarificationRepondue;
import com.xtensus.passosyf.gmp.echanges.infrastructure.EchangeJdbc;
import com.xtensus.passosyf.gmp.echanges.infrastructure.EchangeJdbc.Echange;
import com.xtensus.passosyf.gmp.echanges.infrastructure.EchangeJdbc.Etat;
import com.xtensus.passosyf.gmp.echanges.infrastructure.EchangeJdbc.Message;
import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import com.xtensus.passosyf.gmp.shared.journal.ActionJournal;
import com.xtensus.passosyf.gmp.shared.journal.Journal;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import com.xtensus.passosyf.gmp.shared.security.UtilisateurCourant;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lecture des demandes des fournisseurs et réponses, dans le périmètre de l'utilisateur. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EchangeService {

    private static final int LONGUEUR_OBJET_DOCUMENT = 100;

    private final EchangeJdbc echanges;
    private final AppelsOffres appelsOffres;
    private final Documents documents;
    private final UtilisateurCourant utilisateur;
    private final ApplicationEventPublisher evenements;
    private final Journal journal;
    private final Horloge horloge;

    public record MessageJoint(Message message, List<DocumentJoint> documents) {
    }

    /** @param etats états qu'une réponse peut donner à l'échange ; vide s'il est clôturé */
    public record Fiche(Echange echange, List<MessageJoint> messages, List<Etat> etats) {
    }

    /** Un échange sans appel d'offres n'a pas de périmètre : seul l'administrateur le voit. */
    public List<Echange> lister(TypeEchange type) {
        Set<Integer> visibles = new HashSet<>(appelsOffres.accessibles());
        boolean administrateur = utilisateur.aRole(Roles.ADMIN);
        return echanges.lister(type).stream()
                .filter(e -> e.appelOffresId() == null ? administrateur : visibles.contains(e.appelOffresId())).toList();
    }

    public Fiche obtenir(TypeEchange type, int id) {
        Echange echange = trouver(type, id);
        return new Fiche(echange, echanges.messages(type, id).stream()
                .map(m -> new MessageJoint(m, documents.lister(new Rattachement(type.document(), m.id())))).toList(),
                cloture(type, echange) ? List.of() : echanges.etats(type));
    }

    /**
     * Réponse, changement d'état et document s'enregistrent ensemble ou pas du tout. Le document d'une
     * clarification rejoint aussi ceux de l'appel d'offres, pour que tous les fournisseurs le voient.
     */
    @Transactional
    public Fiche repondre(TypeEchange type, int id, int etatId, String message, Optional<Depot> depot) {
        Echange echange = trouver(type, id);
        if (cloture(type, echange)) {
            throw new BusinessException("GMP-ECHANGE-002", "Cet échange est clôturé.", HttpStatus.CONFLICT);
        }
        if (echanges.etats(type).stream().noneMatch(e -> e.id() == etatId)) {
            throw new BusinessException("GMP-ECHANGE-001", "Cet état ne peut pas être donné par une réponse.", HttpStatus.BAD_REQUEST);
        }
        int reponse = echanges.repondre(type, id, etatId, message.strip(), horloge.aujourdhui());
        depot.ifPresent(d -> documents.deposer(new Rattachement(type.document(), reponse), d));
        if (type == TypeEchange.CLARIFICATION && echange.appelOffresId() != null) {
            String objet = message.strip().substring(0, Math.min(message.strip().length(), LONGUEUR_OBJET_DOCUMENT));
            depot.ifPresent(d -> documents.deposer(new Rattachement(Rattachement.Type.APPEL_OFFRES, echange.appelOffresId()),
                    new Depot("Clarification", objet, null, d.nomFichier(), d.contenu())));
            evenements.publishEvent(new ClarificationRepondue(reponse, echange.appelOffresId()));
        }
        journal.tracer(ActionJournal.AJOUT, "Réponse : " + type.name().toLowerCase() + " " + id);
        return obtenir(type, id);
    }

    public Fichier lireDocument(TypeEchange type, int id, int messageId, int documentId) {
        trouver(type, id);
        if (echanges.messages(type, id).stream().noneMatch(m -> m.id() == messageId)) {
            throw introuvable();
        }
        return documents.lire(new Rattachement(type.document(), messageId), documentId);
    }

    private Echange trouver(TypeEchange type, int id) {
        return lister(type).stream().filter(e -> e.id() == id).findFirst().orElseThrow(EchangeService::introuvable);
    }

    private static boolean cloture(TypeEchange type, Echange echange) {
        return echange.etatId() != null && echange.etatId() == type.etatCloture();
    }

    private static BusinessException introuvable() {
        return new BusinessException("GMP-ECHANGE-404", "Échange introuvable.", HttpStatus.NOT_FOUND);
    }
}
