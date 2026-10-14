# Configuration du frontend

Ce dossier contient l’application Angular et ses fichiers de configuration.

- `package.json` déclare les commandes npm et les dépendances du frontend.
- `package-lock.json` verrouille les versions exactes résolues par npm.
- `angular.json` configure la compilation, le serveur local et les tests Angular.
- `tsconfig.json`, `tsconfig.app.json` et `tsconfig.spec.json` règlent la compilation TypeScript de l’application et des tests.

Ces fichiers sont au format JSON strict : les commentaires y invalideraient la syntaxe. Leur rôle est documenté ici, à proximité des fichiers concernés.

## Organisation de l’application

- `src/app/core/api` regroupe les appels HTTP réutilisés par plusieurs fonctionnalités.
- `src/app/core/models` contient les contrats partagés avec l’API.
- `src/app/features/users/pages/register` contient l’écran d’inscription et son formulaire.
- `src/app/features/wallets/pages/wallet-dashboard` contient le tableau de bord du portefeuille.
- `src/app/features/wallets/models` contient le modèle d’affichage propre à ce tableau de bord.
- `src/app/app.routes.ts` relie les URL aux pages autonomes.
