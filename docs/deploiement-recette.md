# Déploiement en recette

**Pas encore possible** : l'incrément de base de données dépend du dump de GMP, attendu. La suite décrit ce qui est déjà fixé.

Toute la configuration passe par des variables d'environnement. Aucune adresse de serveur, aucun identifiant ni mot de passe n'est écrit dans les dépôts. L'équipe de développement ne lance aucun script en recette.

## 1. Base de données

À compléter avec l'incrément. Sauvegarder d'abord la base de l'ancienne application, puis essayer l'incrément sur une copie.

## 2. Backend

Variables : voir `deploiement/recette.env.exemple`. Lancement : `java -jar gmp-backend-<version>.jar`, avec Java 25.
Santé : `/actuator/health`. L'état est `DOWN` si une table ou une colonne utilisée par GMP manque.

## 3. Frontend

`npm run build`, puis produire `config.json` à côté de `index.html` depuis `deploiement/config.template.json` (`GMP_API_URL`, `GMP_OIDC_ISSUER`, `GMP_OIDC_CLIENT_ID=gmp-frontend`). Le serveur web renvoie `index.html` pour les routes de l'application.

## 4. Keycloak (realm `gmp`)

- Thème : copier `keycloak/themes/passosyf` ; « Login theme » = `passosyf` ; langues `fr` et `en`, `fr` par défaut.
- Inscription désactivée, « Forgot password » et « Brute force detection » activés, politique de mot de passe de `keycloak/realm-gmp.json`.
- Rôles : voir `lot-0-socle.md`.
- Client public `gmp-frontend`, « Standard flow » avec PKCE S256, adresses du frontend de recette.
- Serveur SMTP du realm, indispensable pour « Mot de passe oublié ».
- **Ne pas importer `keycloak/realm-gmp.json` tel quel** : il contient des comptes de test au mot de passe connu et le client `gmp-outils-dev`.

## 5. Sécurité

Le dépôt de l'ancienne application contient des mots de passe en clair, signalés dans l'audit. Ils sont à changer ou à révoquer. Aucun n'est repris.
