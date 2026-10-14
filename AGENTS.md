# Repository contribution rules

- Keep each independent feature on its own `feature/<short-name>` branch.
- Keep each focused defect fix on its own `fix/<short-name>` branch.
- Start new feature branches from `main` when `main` has a commit, and inspect the Git status before switching branches.
- Do not combine unrelated features or fixes in one branch.
- Do not commit, push, or merge unless the user asks.
- If the repository has no baseline commit, do not invent Git author details; report that a baseline commit is needed for branches to have separate histories.
- Rédiger les commentaires de code en français et les regrouper au niveau des packages, classes, méthodes ou sections cohérentes; ne pas commenter chaque ligne ni les constructions évidentes.
- Dans le backend Java, utiliser Lombok pour générer les accesseurs et constructeurs répétitifs lorsque cela reste compatible avec JPA; garder les règles de domaine dans les services et entités.
- Utiliser MapStruct pour les conversions entre entités et DTO, avec des mappings explicites lorsque les noms ou règles diffèrent.
- Fixer les horodatages métier dans les services applicatifs; ne pas ajouter de callbacks de persistance comme `@PrePersist` aux entités.
- Dans Angular, réserver `core` aux API, modèles et éléments partagés, et regrouper les pages, modèles et composants spécifiques sous leur feature.
- Pour les formats qui interdisent les commentaires, comme JSON et les fichiers de verrouillage générés, préserver leur validité et documenter leur rôle dans un README voisin.
