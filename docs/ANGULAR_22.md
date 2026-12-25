# Passer d'Angular 21 à 22

Méthode : une interface testée, un commit propre, `ng update @angular/core@22 @angular/cli@22`, puis relecture de chaque
changement.

| Changement | Ce que l'outil a fait | Décision |
|---|---|---|
| Node 22.22.3 ou 24.15 au minimum | arrêt avant toute modification | montée faite dans un conteneur Node 24 ; image et CI en Node 24 |
| TypeScript 5.9 → 6.0 | version mise à jour | accepté, aucune erreur de compilation |
| Détection des changements `OnPush` par défaut | a ajouté `Eager` pour garder l'ancien comportement | **retiré** : tout l'état affiché est dans des signaux |
| `HttpClient` utilise `fetch` par défaut | a ajouté `withXhr()` | **retiré** : l'interface ne suit pas la progression des envois, seul cas où XHR reste utile ici |
| Deux nouveaux avertissements des modèles HTML | désactivés dans `tsconfig.app.json` | gardé tel quel |

Contrôle : les 6 mêmes tests passent avant et après. Le fichier JavaScript principal passe de 197 à 215 Ko.
