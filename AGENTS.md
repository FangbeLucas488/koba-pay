# Repository contribution rules

- Keep each independent feature on its own `feature/<short-name>` branch.
- Keep each focused defect fix on its own `fix/<short-name>` branch.
- Start new feature branches from `main` when `main` has a commit, and inspect the Git status before switching branches.
- Do not combine unrelated features or fixes in one branch.
- Do not commit, push, or merge unless the user asks.
- If the repository has no baseline commit, do not invent Git author details; report that a baseline commit is needed for branches to have separate histories.
- À partir de maintenant, tout code source créé ou modifié doit documenter en français chaque ligne porteuse de code avec un commentaire valide, sur la ligne ou immédiatement avant.
- Appliquer cette règle aux sources Java, TypeScript, JavaScript, HTML, CSS, scripts, YAML et XML, sans ajouter de commentaires aux lignes vides.
- Pour les formats qui interdisent les commentaires, comme JSON et les fichiers de verrouillage générés, préserver leur validité et documenter leur rôle dans un README voisin.
