# TimeOff Demo (Android)

Application Android (Jetpack Compose) réalisée comme maquette de gestion des congés.

> Ce dépôt est publié comme **projet portfolio** : il montre l'architecture, les écrans, la persistance locale et la synchronisation, mais il n'est pas maintenu comme produit final.

## Ce que le projet montre

- Authentification + session locale
- Consultation / création / suivi des demandes de congés
- Données locales avec Room
- Synchronisation via WorkManager
- Architecture par couches (services API, repositories, viewmodels, UI Compose)

## Stack technique

- Kotlin
- Jetpack Compose
- Room
- WorkManager
- XML-RPC client (intégration Odoo)

## Important

- Le backend d'origine n'est pas inclus dans ce dépôt public.
- Les paramètres Odoo présents dans le code sont des **placeholders**.
- Les tests d'intégration réseau utilisent des variables d'environnement:
  - `ODOO_TEST_LOGIN`
  - `ODOO_TEST_PASSWORD`

## Lancer le projet

```bash
./gradlew assembleDebug
```

Selon votre environnement, un SDK Android compatible doit être installé.
