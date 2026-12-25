# Lot 1 : paramétrage

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP : le dump est attendu. Aucun changement de schéma, aucun script à passer.

## Référentiels

| N° | Règle |
|---|---|
| R1 [D] | Un seul écran et un seul service remplacent les écrans quasi identiques de `viewsGMP0`. Les champs obligatoires sont ceux des anciens écrans. |
| R2 [A] | Un élément utilisé ne se supprime pas. Le contrôle est fait par l'application et par les clés étrangères ; l'ancienne application masquait l'erreur. |
| R3 [A] | Les éléments dont l'identifiant est écrit en dur dans l'ancien code ne se suppriment pas : types de critère 1 à 3, nature de critère 1, types de procès-verbal 2, 3, 4, 6, 7 et 8. |
| R4 [D] | États et types de facture en lecture seule : les règles comparent leurs identifiants. L'ancien écran permettait de modifier les états. |
| R5 [D] | Deux tables de secteurs existent. Seule `secteuractivitee`, liée aux lots, est gérée. `secteuractivite` n'est pas modifiée. |
| R6 [D] | Écrans ajoutés, absents de l'ancienne application : types d'intervention, priorités, catégories de plainte. |
| R7 [D] | Lecture ouverte à tout utilisateur connecté, écriture réservée à `GMP_ADMIN`. |
| R8 [R] | Chaque action est écrite dans `trace`. |

Écrans non repris : événements, transactions, pourcentages, étapes, sauvegarde et restauration (Q31 pour les deux derniers).

## Critères d'une catégorie de projet

| N° | Règle |
|---|---|
| C1 [R] | Un critère affecté copie ses valeurs habituelles (éliminatoire, note, limite). |
| C2 [A] | L'opérateur est copié aussi : l'ancienne application l'oubliait. |
| C3 [D] | Les valeurs peuvent ensuite être adaptées à la catégorie. |
| C4 [A] | Une catégorie qui contient des critères ne se supprime pas ; l'ancienne application supprimait les affectations sans le dire. |

## Paramètres

| N° | Règle |
|---|---|
| P1 [D] | Seuls la valeur et le contenu se modifient : les règles lisent les paramètres par leur nom. |
| P2 [A] | Une valeur exprimée en % reste entre 0 et 100. |
| P3 [R] | Le modèle des appels d'offres est copié dans chaque nouvel AO (lot 3). Le modifier ne change pas les AO existants. |

## Vérifications du 25/12/2026

- Backend : 15 tests réussis, dont 12 sur MySQL 8.4.
- Frontend : 33 tests, Prettier, compilation de production.
- Parcours Playwright sur les vrais serveurs : 29 rubriques, ajout, suppression, refus, critères, paramètres, accès refusé au lecteur, mobile.

## Questions

Voir [`questions-et-remarques.md`](questions-et-remarques.md).
