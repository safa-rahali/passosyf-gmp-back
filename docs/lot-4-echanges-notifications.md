# Lot 4 : échanges et notifications

Légende : **[R]** règle conservée, **[A]** anomalie corrigée, **[D]** décision de mise en œuvre à confirmer.

**Testé sur la base provisoire** (`db/provisoire`), pas sur les données de GMP. Script à passer : `db/scripts/002_notifications.sql` (une nouvelle table, retour arrière fourni).

## Échanges

Clarifications, correspondances et plaintes sont créées par les fournisseurs sur leur portail. GMP les affiche et y répond.

| N° | Règle |
|---|---|
| E1 [R] | Une réponse comporte un message (1000 caractères) et un nouvel état, et peut joindre un fichier. L'état initial ne peut pas être redonné. |
| E2 [R] | Un échange clôturé ne reçoit plus de réponse. |
| E3 [A] | Réponse, état et fichier s'enregistrent ensemble ou pas du tout. Avant, un fichier refusé laissait la réponse enregistrée. |
| E4 [R] | La réponse à une clarification prévient tous les fournisseurs invités, et son fichier rejoint les documents de l'appel d'offres. |
| E5 [R] | Une réponse à une plainte ou à une correspondance n'envoie pas d'e-mail (N14). |
| E6 [D] | L'utilisateur voit les échanges des appels d'offres de son périmètre. Sans appel d'offres, une plainte n'est visible que de l'administrateur (N16). |

Lecture : administrateur, gestionnaire des AO, lecteur. Réponse : administrateur et gestionnaire des AO. Les identifiants des états (90 à 99) viennent de l'ancien code ; leurs libellés sont à vérifier sur le dump.

La fiche d'un fournisseur affiche maintenant les pièces de son inscription, à lire avant d'activer son compte.

## Notifications

| E-mail | Destinataires |
|---|---|
| Avis d'appel d'offres | Fournisseurs du type de marché, à chaque enregistrement de l'avis [R] |
| Annulation | Fournisseurs invités [R] |
| Réponse à une clarification | Fournisseurs invités [R] |
| Activation ou désactivation d'un compte | Le fournisseur [R] |

- [A] Un e-mail par destinataire : aucun fournisseur ne voit l'adresse des autres.
- [A] Les e-mails passent par une file (`gmp_notification_envoi`), avec cinq essais. Un serveur d'envoi arrêté ne bloque plus l'action.
- [A] Le nom de l'organisme remplace le nom écrit en dur dans les e-mails de compte.
- [D] Modèles et historique : « Paramétrage, Notifications ». L'objet reste limité à 20 caractères (N17).
- Attribution, non-attribution et relance pour documents manquants viendront avec les lots concernés.

Configuration : `GMP_SMTP_HOST`, `GMP_SMTP_PORT`, `GMP_SMTP_USER`, `GMP_SMTP_PASSWORD`, `GMP_SMTP_FROM`. **Sans serveur configuré, aucun e-mail n'est enregistré ni envoyé.** En recette, utiliser un serveur de test : les adresses de la base sont celles de vrais fournisseurs.

## Vérifications du 25/12/2026

- Backend : tests unitaires, de modularité et d'intégration sur MySQL 8.4 (Alfresco et serveur d'envoi simulés).
- Frontend : 43 tests et compilation de production.
- Parcours Playwright sur de vrais serveurs, avec Alfresco 26.1 et Mailpit : réponse avec fichier, téléchargement identique, clôture, e-mails reçus et repères remplacés, modification d'un modèle, droits, mobile.
- Non vérifié : lecture d'une pièce déposée par le vrai portail, envoi par un vrai serveur.

## À faire en recette

1. Sauvegarder la base, puis exécuter `002_notifications.sql`.
2. Renseigner les variables `GMP_SMTP_*` avec un serveur de test.
3. Relire les modèles, puis répondre à une clarification fictive.
