# Questions, hypothèses et remarques

Liste unique, à traiter une fois tous les lots réalisés (consigne du 25/12/2026). Les questions Q1 à Q32 sont celles de l'[audit](analyse-application-heritee.md) ; la proposition par défaut est appliquée en attendant.

## À fournir

| Élément | Conséquence tant qu'il manque |
|---|---|
| Dump de la base `wwwgmpsppminefid` | Tests sur une base provisoire tirée de l'ancien mapping. Pas de base de référence, de conversion utf8mb4, d'incrément ni de fusion dans `main`. |
| Dépôt `passosyf-gmp-back` en privé | Les lots suivants du backend ne sont pas poussés tant qu'il est public. |

## Hypothèses appliquées

| N° | Hypothèse | Lot |
|---|---|---|
| Q1 à Q4 | Dépôts `-back` et `-front`, base séparée, préfixe `gmp_`, sept rôles | 0 |
| Q29 | Tunisie, `Africa/Tunis`, français seul | 0 |
| Q31 | Ni sauvegarde ni restauration depuis l'application, comptes dans Keycloak | 0, 1 |

## Nouvelles questions

| N° | Question | Choix appliqué | Lot |
|---|---|---|---|
| N1 | Les états doivent-ils rester modifiables ? | Non, lecture seule : les règles comparent leurs identifiants. | 1 |
| N2 | `secteuractivite` sert-elle encore ? | Seule `secteuractivitee`, liée aux lots, est gérée. | 1 |
| N3 | Les événements, transactions, pourcentages et étapes sont-ils encore paramétrés ? | Écrans non repris. | 1 |
| N4 | Les valeurs d'un critère peuvent-elles être adaptées à une catégorie ? | Oui. | 1 |

## À vérifier sur le dump

- Longueurs, types et clés étrangères : ils viennent du mapping, pas de la base.
- `lot`, `phase` et les trois tables de détail des soumissions : numéro généré par la base (supposé, car l'ancien code ne le renseigne pas).
- Libellés réels des états et des types de procès-verbal.
