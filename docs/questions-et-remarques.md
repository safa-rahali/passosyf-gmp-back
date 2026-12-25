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
| Q9 | La liste rouge bloque invitation, soumission et contrat pendant la période | 2 |
| Q31 | Ni sauvegarde ni restauration depuis l'application, comptes dans Keycloak | 0, 1 |

## Nouvelles questions

| N° | Question | Choix appliqué | Lot |
|---|---|---|---|
| N1 | Les états doivent-ils rester modifiables ? | Non, lecture seule : les règles comparent leurs identifiants. | 1 |
| N2 | `secteuractivite` sert-elle encore ? | Seule `secteuractivitee`, liée aux lots, est gérée. | 1 |
| N3 | Les événements, transactions, pourcentages et étapes sont-ils encore paramétrés ? | Écrans non repris. | 1 |
| N4 | Les valeurs d'un critère peuvent-elles être adaptées à une catégorie ? | Oui. | 1 |
| N5 | Deux fournisseurs peuvent-ils avoir le même matricule fiscal ? | Oui, comme dans l'ancienne application. | 2 |
| N6 | La composition d'une commission déjà affectée peut-elle changer ? | Non. | 2 |
| N7 | `utilisateursLogin` contient-il l'identifiant Keycloak des membres ? | Supposé ; sinon l'administrateur le saisit dans « Personnes ». | 2 |

## À vérifier sur le dump

- Longueurs, types et clés étrangères : ils viennent du mapping, pas de la base.
- `lot`, `phase` et les trois tables de détail des soumissions : numéro généré par la base (supposé, car l'ancien code ne le renseigne pas).
- Libellés réels des états et des types de procès-verbal.
- Montants : le mapping les déclare en `float`, soit environ 7 chiffres significatifs. Si c'est aussi le type en base, les millimes se perdent au-delà d'environ 16 000 dinars. Proposition : conversion en `DECIMAL(18,3)` avec script et retour arrière, après accord.
