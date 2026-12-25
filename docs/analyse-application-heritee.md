# Analyse de l'application héritée

L'audit complet est dans le document [Audit de l'application GMP héritée](https://claude.ai/artifact/3ciCkXgsaYsVHymCNUW1Ko) : inventaire avec fichiers sources, règles R1 à R18, anomalies A1 à A23, questions Q1 à Q32, dépendances et lots. Il est privé par défaut : le demander à son propriétaire.

## Hypothèses retenues pour le lot 0, à confirmer

| Question | Hypothèse |
|---|---|
| Q1, dépôts | `passosyf-gmp-back` et `passosyf-gmp-front` |
| Q2, base | Base propre à GMP, séparée de celle de la commission |
| Q3, nouvelles tables | Préfixe `gmp_` |
| Q4, rôles | Sept rôles (voir `lot-0-socle.md`), périmètre par autorité contractante |

Les autres questions restent ouvertes. Aucune règle métier n'est codée au lot 0.

## Lots prévus

| Lot | Modules |
|---|---|
| 0 | `shared` |
| 1 | `parametrage` |
| 2 | `fournisseurs`, `commissions` |
| 3 | `appelsoffres` (isolé derrière une interface), `documents` |
| 4 | `echanges`, `notifications` |
| 5 | `depouillement` |
| 6 | `contrats` |
| 7 | `execution` |
| 8 | `facturation` |
| 9 | `cloture` |
| 10 | `pilotage` |
