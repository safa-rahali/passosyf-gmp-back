# Questions, hypothèses et remarques

Liste unique, à traiter une fois tous les lots réalisés (consigne du 25/12/2026). Les questions Q1 à Q32 sont celles de l'[audit](analyse-application-heritee.md) ; la proposition par défaut est appliquée en attendant.

## À fournir

| Élément | Conséquence tant qu'il manque |
|---|---|
| Dump de la base `wwwgmpsppminefid` | Tests sur une base provisoire tirée de l'ancien mapping. Pas de base de référence, de conversion utf8mb4, d'incrément ni de fusion dans `main`. |
| Dépôt `passosyf-gmp-back` en privé | Le code et l'audit de l'ancienne application sont lisibles par tous. Branches publiées le 25/12/2026 à la demande de Férid Baklouti. |
| Cinq taux du décompte (retenues et pénalités) | Le décompte des contrats ne se calcule pas. |
| Exemples PDF des anciens rapports et lettres | Mise en page de PPM et textes de lettres proposés. |

## Hypothèses appliquées

| N° | Hypothèse | Lot |
|---|---|---|
| Q1 à Q4 | Dépôts `-back` et `-front`, base séparée, préfixe `gmp_`, sept rôles | 0 |
| Q29 | Tunisie, `Africa/Tunis`, français seul | 0 |
| Q9 | La liste rouge bloque invitation, soumission et contrat pendant la période | 2 |
| Q5, Q6 | GMP crée et suit les AO, toujours depuis un dossier PPM, lu dans une copie locale | 3 |
| Q7 | Dossiers validés du périmètre, sans AO ; état et date minimale paramétrés | 3 |
| Q10 | Suppression au premier état et sans élément lié, sinon annulation motivée | 3 |
| Q12 | Note technique minimale de 70 %, modifiable par lot | 3 |
| Q30 | Dinars à trois décimales, calcul exact par le serveur | 3 |
| Q11 | Ordre administratif, technique, financier par défaut ; choix à l'ouverture de chaque AO | 5 |
| Q13, Q14 | Montant strictement positif sans plafond, TVA à 0 % acceptée | 5 |
| Q15 | Offre TTC la plus basse ; à égalité, choix motivé de la commission | 5 |
| Q16 | Code de contrat unique, garanti par le serveur ; les doublons hérités ne sont pas modifiés | 6 |
| Q19, Q20 | Avenants numérotés, plafond cumulé sur le montant HT initial du contrat | 7 |
| Q17 | Avances cumulées par lot, plafonnées au taux de l'appel d'offres | 8 |
| Q18 | Avance : même part du HT et du TTC du lot, sans double TVA | 8 |
| Q21, Q22 | Pénalité en pour mille du TTC de la phase, plafonnée ; seuls les retards comptent | 9 |
| Q23 | Taux de retenue de garantie séparé, à fournir ; décompte non calculé tant qu'il manque | 9 |
| Q24 | Réception définitive après la garantie, sauf dérogation motivée de l'administrateur | 9 |
| Q25 | Aucun montant hérité recalculé ; requête de contrôle fournie | 9 |
| Q26 | Écrans sans lien dans l'ancien menu : non repris | 10 |
| Q27 | Quatre documents repris : fiche d'AO, résultat du dépouillement, lettres d'acceptation et de relance | 10 |
| Q28 | Écran fictif « Suivi des étapes du contrat » : non repris | 10 |
| Q32 | Anciens documents Alfresco listés sans téléchargement | 3 |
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
| N8 | Peut-on remplacer un cahier ou une commission déjà affectés ? | Non, comme dans l'ancienne application. | 3 |
| N9 | Peut-on publier sans commission ni fournisseur invité ? | Oui, comme avant ; ils sont exigés au dépouillement. | 3 |
| N10 | Le document de décision est-il obligatoire pour la liste rouge ? | Non bloquant : il se dépose après l'inscription. | 3 |
| N11 | Qui voit quels AO ? L'ancien code ne lisait que le plan PPM 75. | Autorités attribuées par l'administrateur ; rien sans attribution. | 3 |
| N12 | Comment les dossiers PPM arrivent-ils dans GMP ? | Copie importée par requête, en attendant une API ou Kafka. | 3 |
| N13 | Quels contenus GMP doit-il modérer pour e-Procurement (Q8) ? | Aucune modération n'existe dans l'ancien code : rien n'est construit avant la réponse. | 4 |
| N14 | Prévenir le fournisseur par e-mail d'une réponse à sa plainte ou à sa correspondance ? | Non, comme avant : il la lit sur le portail. | 4 |
| N15 | Le demandeur d'une clarification n'est pas enregistré dans GMP. Faut-il l'afficher ? | Non : la réponse va à tous les invités, sans nommer personne. | 4 |
| N16 | Une plainte sans appel d'offres n'a pas de périmètre. Qui la traite ? | L'administrateur seul. | 4 |
| N17 | L'objet des e-mails est limité à 20 caractères par l'ancienne table. L'allonger ? | Oui, à 100, par script, si le dump confirme cette longueur. | 4 |
| N18 | Comment e-Procurement dépose-t-il ses demandes ? | Par la base partagée comme avant, puis par une API dédiée à définir ensemble. | 4 |
| N19 | Interdire l'ouverture avant la date de la séance ? | Non : un avertissement s'affiche. | 5 |
| N20 | Le modèle prévoit un ordre où technique et financier se suivent librement (A_TF), que l'ancien code ne traitait pas. Faut-il l'ajouter ? | Non : deux ordres seulement. | 5 |
| N21 | Peut-on corriger une étape déjà validée ? | Non, comme avant. | 5 |
| N22 | Quel état donner à un AO dont tous les lots sont infructueux ? | L'état ne change pas, comme avant ; l'écran affiche « Terminé » et « Infructueux ». | 5 |
| N23 | Relancer par e-mail les fournisseurs dont une pièce manque ? L'ancien modèle `relance_document_manquant` existe. | Oui, avec la lettre de relance du lot 10. | 5 |
| N24 | Qui saisit le dépouillement ? | Les membres de la commission de l'AO et l'administrateur. | 5 |
| N25 | Quand un AO a des lots infructueux, passe-t-il à « contrat conclu » ? L'ancien code attendait un contrat sur tous les lots, donc jamais. | Oui, dès que tous les lots attribués ont un contrat. | 6 |
| N26 | Jusqu'à quel moment peut-on résilier ? L'ancien écran ne le proposait que sur un contrat « Signé », le code l'acceptait toujours. | Seulement à l'état « Signé ». À étendre aux marchés en cours ? | 6 |
| N27 | Après une résiliation, peut-on conclure un nouveau contrat sur les mêmes lots ? | Non, comme avant : les lots restent liés au contrat résilié. | 6 |
| N28 | L'annonce de l'attribution doit-elle partir seule à la création du contrat ? | Non, comme avant : un bouton l'envoie. | 6 |
| N29 | Un fournisseur qui a gagné un autre lot recevait aussi l'e-mail « non attribué ». | Corrigé : seuls les invités sans aucun lot le reçoivent. | 6 |
| N30 | D'où vient la durée prévue d'une phase ? L'ancien code la lit sans jamais l'écrire. | Durée du lot s'il n'a qu'une phase, sinon saisie pendant le suivi ; exigée à la validation. | 7 |
| N31 | L'ordre de service exigeait une caution exactement égale au taux. Accepter une caution supérieure ? | Oui : au moins le montant exigé, à la précision des anciennes colonnes près. | 7 |
| N32 | Un ordre de service peut-il prendre effet dans le futur ? | Oui ; la date d'édition, elle, ne peut pas être future. | 7 |
| N33 | Jusqu'à quand peut-on ajouter un avenant ? L'ancien code ne posait pas de limite. | Jusqu'à la réception provisoire du contrat. | 7 |
| N34 | L'avance doit-elle être récupérée sur les factures ? L'ancien code ne le faisait pas. | Non ; à préciser, avec la règle de récupération. | 8 |
| N35 | Les acomptes doivent-ils être déduits de la facture ? L'ancien code facturait la phase entière sans déduction. | Oui : la facture montre le total, les acomptes déduits et le reste à payer. | 8 |
| N36 | La caution d'avenant se calcule-t-elle sur le contrat ou sur l'avenant ? | Sur le montant du contrat, comme avant. | 8 |
| N37 | Quels sont les vrais états des factures et des avances ? | « Projet », « Approuvée », « Payée » et « Demandée », « Accordée », à vérifier sur le dump. | 8 |
| N38 | Une caution d'avance exige-t-elle une avance déjà saisie ? | Non, comme avant. | 8 |
| N39 | La garantie se compte-t-elle en jours ou en mois ? L'ancienne application emploie les deux pour la même donnée. | En jours, comme dans l'écran du contrat. | 9 |
| N40 | Quand la retenue de garantie est-elle rendue au titulaire ? L'ancien code ne le prévoyait pas. | Rien n'est prévu : elle reste déduite du décompte. | 9 |
| N41 | Les factures déjà établies doivent-elles être déduites du décompte ? L'ancien écran ne le faisait pas. | Le solde garde l'ancien calcul ; une ligne « Reste après factures » s'ajoute. | 9 |
| N42 | Les taux du décompte sont-ils communs à tous les contrats ? | Oui, comme avant : un changement de taux modifie tous les décomptes affichés. | 9 |
| N43 | Le décompte doit-il être figé et enregistré ? La table `decomptedefinitif` existe mais l'ancien code ne la remplit pas. | Non : il est recalculé à chaque lecture. | 9 |
| N44 | Quel est le texte des lettres d'acceptation et de relance ? Les anciens modèles n'ont que l'en-tête. | Textes proposés, modifiables par l'administrateur. À relire. | 10 |
| N45 | Les lettres déjà enregistrées dans `lettre` doivent-elles être reprises ? Elles n'ont ni destinataire ni appel d'offres. | Non : la table reste intacte, les nouvelles lettres sont dans `gmp_lettre`. | 10 |
| N46 | Que se passe-t-il quand le délai d'une relance est dépassé ? | Rien d'automatique : la commission décide. | 10 |
| N47 | La lettre d'acceptation doit-elle attendre la signature du contrat ? | Oui : elle part du contrat, dont elle donne le montant. | 10 |

## À vérifier sur le dump

- Longueurs, types et clés étrangères : ils viennent du mapping, pas de la base.
- `lot`, `phase` et les trois tables de détail des soumissions : numéro généré par la base (supposé, car l'ancien code ne le renseigne pas).
- Libellés réels des états et des types de procès-verbal.
- Montants : le mapping les déclare en `float`, soit environ 7 chiffres significatifs. Si c'est aussi le type en base, les millimes se perdent au-delà d'environ 16 000 dinars. Proposition : conversion en `DECIMAL(18,3)` avec script et retour arrière, après accord.
- Identifiants 1 à 4 des types de cahier, et sens des types de critère 2 et 3 (technique ou financier).
- Identifiants des types de marché : identiques à ceux de PPM ?
- Libellés des 11 états secondaires du dépouillement, et numérotation automatique de `detailfinancier`.
- Codes de contrat en double : `SELECT TRIM(marcheContratCode), COUNT(*) FROM marche GROUP BY 1 HAVING COUNT(*) > 1`.
- Montants attribués des contrats de plusieurs lots : l'ancien calcul ajoutait à chaque lot le total des lots précédents. Les contrats existants sont à contrôler (voir `docs/lot-6-contrats.md`).
- Table `status` (statuts d'intervention) : contenu réel, aujourd'hui remplacé par des valeurs fictives.
- Durée prévue des phases (`phaseDureeExecution`) : remplie ou non dans la base réelle ?
