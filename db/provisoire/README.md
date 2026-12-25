# Base provisoire

Pour les tests et le développement seulement, en attendant le dump de GMP. **Ne jamais passer ces scripts sur un serveur.**

- `01_schema_mapping.sql` : 110 tables produites à partir du mapping Hibernate de l'ancienne application. Ce n'est pas la base réelle : types, clés et auto-incréments sont ceux que le mapping laisse supposer.
- `02_donnees_fictives.sql` : données inventées. Seuls les identifiants et noms de paramètres cités par l'ancien code sont repris.

À l'arrivée du dump : remplacer ce dossier par la base de référence anonymisée, relancer tous les tests, corriger les écarts, puis supprimer ce dossier.
