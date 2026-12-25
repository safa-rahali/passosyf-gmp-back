# Lot 2 : fournisseurs et commissions

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Aucun changement de schéma, aucun script à passer.

## Fournisseurs

| N° | Règle |
|---|---|
| F1 [R] | Champs obligatoires de l'ancien formulaire. Un nouveau fournisseur a un compte inactif. |
| F2 [R] | Le gestionnaire active ou désactive le compte (états 71 et 69). L'e-mail d'information vient au lot 4. |
| F3 [R] | Un fournisseur qui a une soumission ne se supprime pas. [A] Le contrôle couvre aussi invitations, plaintes, documents, paiements et liste rouge. |
| F4 [A] | La ville doit appartenir au gouvernorat, et le gouvernorat au pays. |
| F5 [D] | La liste rouge exclut entre les dates de début et de fin, bornes comprises. Sans date de fin, l'exclusion dure (Q9). Les lots 3, 5 et 6 l'appliquent. |
| F6 [R] | L'ancien écran exigeait une pièce jointe à l'inscription en liste rouge. Le dépôt de documents arrive au lot 3. |
| F7 [D] | Lecture : administrateur, gestionnaires, lecteur. Écriture : administrateur et gestionnaire des appels d'offres. |

## Commissions

| N° | Règle |
|---|---|
| C1 [R] | Deux membres au moins, président compris. Un seul président. |
| C2 [A] | Président et membres s'enregistrent ensemble, tous différents, avec l'effectif exact. |
| C3 [D] | Une commission affectée à un appel d'offres ne change plus de composition et ne se supprime pas. |
| C4 [A] | Un membre (`GMP_COMMISSION`) ne voit que ses commissions. Son compte est reconnu par `utilisateurs.utilisateursLogin`, égal à l'identifiant Keycloak. |
| C5 [D] | L'annuaire des personnes n'est modifié que par l'administrateur, car il ouvre des accès. Le mot de passe hérité n'est ni lu ni affiché. |

## Pour les autres modules

`Fournisseurs` (existe, exclu), `Commissions` (complète, utilisateur membre) et `Referentiels` (existe, état par catégorie et ordre) sont les seules portes d'entrée.

## Vérifications du 25/12/2026

- Backend : 24 tests réussis, dont 21 sur MySQL 8.4 (deux corrigés puis relancés seuls).
- Frontend : 37 tests, compilation de production.
- Parcours Playwright sur les vrais serveurs : création, activation, modification, liste rouge, composition, périmètre du membre, lecture seule, mobile.

## Questions

Voir [`questions-et-remarques.md`](questions-et-remarques.md).
