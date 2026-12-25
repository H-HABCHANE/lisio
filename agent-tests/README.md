# Agent local de tests Java

Un petit modèle de langage (Qwen3-4B, 2,5 Go) écrit des tests JUnit pour une classe Java. Il tourne sur le processeur du PC :
**le code ne sort pas de la machine**.

```
classe Java ─► modèle ─► contrôle du texte ─► compilation ─► exécution ─► erreurs ajoutées exprès (PIT)
                 ▲                                │              │                    │
                 └──────────── 2 corrections au plus : erreur de compilation, test en échec, ligne mal testée
                                                                                      │
                                             proposition dans agent-tests/propositions/ ─► relecture humaine
```

- **Le code du modèle n'est jamais lancé directement** : conteneur sans réseau, sans droits, disque en lecture seule, mémoire
  et durée limitées.
- **L'agent ne modifie pas le dépôt.** Un test en échec est désactivé et signalé « à examiner », jamais effacé : il montre
  peut-être un vrai défaut.
- **Des tests verts ne suffisent pas.** PIT modifie le code (condition inversée, limite décalée...) et compte combien de ces
  erreurs sont détectées. L'agent reçoit les lignes mal testées.

## Utilisation

```bash
./mvnw -f agent-tests/pom.xml dependency:copy-dependencies -DoutputDirectory=outils
docker run -d -p 127.0.0.1:8081:8080 -v DOSSIER_DU_MODELE:/m:ro ghcr.io/ggml-org/llama.cpp:server \
  -m /m/Qwen3-4B-Q4_K_M.gguf -c 6144 -t 4 --parallel 1 --jinja --spec-type ngram-mod
python3 agent-tests/agent_tests.py src/main/java/fr/lisio/redaction/Slug.java
```

Tests de l'agent : `cd agent-tests && python3 -m unittest`. Mesure complète : `python3 agent-tests/evaluer.py`.

## Résultat mesuré

Consigne réglée sur `Slug`, puis figée ; mesure sur 4 autres classes, 2 essais chacune
([`resultats.json`](resultats.json), avec le code écrit par le modèle).

| | Premier jet | Après 2 corrections au plus |
|---|---|---|
| Fichiers qui compilent | 5 sur 8 | 6 sur 8 |
| Tests justes | 19 sur 33 | 36 sur 51 |
| Fichiers dont tous les tests sont justes | 1 sur 8 | 1 sur 8 |
| Erreurs ajoutées exprès détectées | 31 sur 160 (19 %) | 35 sur 160 (22 %) |

**Conclusion : ce petit modèle ne remplace pas un développeur**, et se corriger seul l'aide peu.

- **Des tests verts peuvent ne presque rien vérifier** : sur `TempsDeLecture`, 19 tests réussis sur 19 ne détectent que 9 erreurs
  sur 20. Compter les tests ou regarder s'ils passent aurait donné une fausse confiance.
- Il se trompe surtout sur la valeur attendue (`Formules`) et sur les types : un entier donné là où Java veut un `short`. Même
  avec le message du compilateur, il ne corrige pas toujours.
- Une à sept minutes par classe sur un PC portable à 4 cœurs.

Limites : 4 petites classes d'un seul projet, 8 essais, un seul modèle. Les tests décrivent le code tel qu'il est : ils
protègent d'une régression, ils ne trouvent pas une règle métier fausse. Certaines erreurs ajoutées ne changent pas le
comportement et sont donc impossibles à détecter.
