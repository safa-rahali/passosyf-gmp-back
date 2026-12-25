# État des lots au 25/12/2026

Les lots 0 à 10 sont développés, chacun sur sa branche `lot-N/<nom>`, bâtie sur la précédente. **Rien n'est fusionné dans `main` ni installé en recette.**

| Lot | Contenu | Documentation |
| --- | --- | --- |
| 0 | Socle | [lot 0](lot-0-socle.md) |
| 1 | Paramétrage | [lot 1](lot-1-parametrage.md) |
| 2 | Fournisseurs et commissions | [lot 2](lot-2-fournisseurs-commissions.md) |
| 3 | Appels d'offres et documents | [lot 3](lot-3-appels-offres-documents.md) |
| 4 | Échanges et notifications | [lot 4](lot-4-echanges-notifications.md) |
| 5 | Dépouillement | [lot 5](lot-5-depouillement.md) |
| 6 | Contrats | [lot 6](lot-6-contrats.md) |
| 7 | Exécution | [lot 7](lot-7-execution.md) |
| 8 | Facturation | [lot 8](lot-8-facturation.md) |
| 9 | Réceptions et clôture | [lot 9](lot-9-cloture.md) |
| 10 | Tableau de bord, rapports et lettres | [lot 10](lot-10-pilotage.md) |

## Ce qui est testé, et sur quelle base

- **Base** : MySQL 8.4 avec un schéma provisoire tiré du mapping Hibernate de l'ancienne application, et des données fictives (`db/provisoire`). Aucun test n'a porté sur la vraie base de GMP, dont le dump est attendu. Le fichier `gmp2021.sql` reçu est la base de PPM : il n'a pas servi.
- **Tests automatiques** : au lot 10, 10 tests unitaires et de modularité et 63 tests d'intégration passent.
- **Parcours dans un navigateur** : sur de vrais serveurs locaux (application, MySQL, Keycloak).

## Ce qui manque

- La vérification sur les vraies tables, la base de référence anonymisée, la conversion utf8mb4 et les incréments de recette : ils attendent le dump.
- Le décompte des contrats : ses cinq taux sont vides.
- La modération des contenus d'e-Procurement : elle n'est pas définie (Q8).
- Le téléchargement des anciens documents Alfresco (Q32).

## Questions Q1 à Q32 : toutes ouvertes

Aucune n'a reçu de réponse. Le code suit ces hypothèses ; les questions N1 à N47, apparues pendant les lots, sont dans [questions et remarques](questions-et-remarques.md).

| N° | Question | Hypothèse appliquée |
| --- | --- | --- |
| Q1 | Quels dépôts cibles ? | `passosyf-gmp-back` et `passosyf-gmp-front` |
| Q2 | Base séparée ou base de la commission ? | Base séparée, noms de tables conservés |
| Q3 | Quel préfixe pour les nouvelles tables ? | `gmp_` |
| Q4 | Quels rôles ? | Realm `gmp`, sept rôles, périmètre par autorité contractante |
| Q5 | GMP crée-t-il des AO ou les suit-il seulement ? | Les deux, dans un module isolé derrière une interface |
| Q6 | Un AO est-il toujours rattaché à un dossier PPM ? | Oui, lu dans une copie locale |
| Q7 | Quels dossiers PPM proposer ? | Dossiers validés du périmètre, sans AO ; état et date minimale paramétrés |
| Q8 | GMP reprend-il les comptes, les plaintes et la modération pour e-Procurement ? | Comptes et réponses : oui. Modération : rien n'est construit, faute de définition |
| Q9 | La liste rouge bloque-t-elle un fournisseur ? | Oui : invitation, soumission et contrat, pendant la période |
| Q10 | Peut-on supprimer un AO ou un contrat ? | Au premier état et sans élément lié ; sinon annulation de l'AO ou résiliation du contrat, avec motif |
| Q11 | Quel ordre de dépouillement ? | Administratif, technique, financier par défaut ; choix à l'ouverture |
| Q12 | Note éliminatoire de 70 % ? | 70 % par défaut, modifiable par lot ; la note doit dépasser le seuil |
| Q13 | Offre limitée à 10 000 000 ? | Non : montant positif, sans plafond |
| Q14 | Écarter les lignes à TVA 0 % ? | Non : elles sont acceptées |
| Q15 | Attribution au moins-disant ? | Oui, sur le montant TTC ; à égalité, choix motivé de la commission |
| Q16 | Code de contrat unique ? | Oui ; les doublons hérités ne sont pas modifiés |
| Q17 | Plafond d'avances sur le cumul du lot ? | Oui, au taux de l'appel d'offres |
| Q18 | Quelle base pour l'avance ? | Même part du HT et du TTC du lot, sans double TVA |
| Q19 | Quelle base pour le plafond des avenants ? | Montant HT initial du contrat, cumul des avenants |
| Q20 | Plusieurs avenants par marché ? | Oui, numérotés |
| Q21 | Comment calculer les pénalités ? | Pour mille du TTC de la phase, avec un plafond |
| Q22 | Une avance de calendrier compense-t-elle un retard ? | Non : seuls les retards comptent |
| Q23 | Quel taux de retenue de garantie ? | Paramètre distinct, à fournir ; le décompte ne se calcule pas sans lui |
| Q24 | Réception définitive après la garantie ? | Oui, sauf dérogation motivée de l'administrateur |
| Q25 | Recalculer les montants déjà enregistrés ? | Non ; une requête de contrôle est fournie |
| Q26 | Quels écrans ne servent plus ? | Les pages sans lien dans l'ancien menu ne sont pas reprises |
| Q27 | Quels rapports livrer ? | Fiche d'AO, résultat du dépouillement, lettres d'acceptation et de relance |
| Q28 | Reprendre l'écran « Suivi des étapes du contrat » ? | Non : il n'affichait que des données fictives |
| Q29 | Quel pays, quel fuseau ? | Tunisie, `Africa/Tunis`, français seul |
| Q30 | Quelle devise, quelle précision ? | Dinar, trois décimales, calcul exact par le serveur |
| Q31 | Reprendre scanner, sauvegarde et administration LDAP ? | Non ; comptes dans Keycloak |
| Q32 | Reprendre les anciens documents Alfresco ? | Ils sont listés, sans téléchargement |
