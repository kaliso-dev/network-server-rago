---
type: technique
tags: [ci, github-actions]
maj: 2026-12-10
---
# CI GitHub Actions

Un seul workflow : `.github/workflows/ci.yml` (668 lignes sur la pile #82 → #116 ; 616 sur `main`, qui n'a pas `arena-test` ; la PR #118 en ajoute 41 au job `local-server`). Retour à [[Construire et tester]].

- **Déclencheurs** : push sur `main`, chaque pull request, lancement à la main (`workflow_dispatch`). `concurrency` par ref, un nouveau push annule le précédent. Permissions `contents: read`.
- **Jobs** (14 avec les matrices) :

| Job | Nom affiché | Détail |
|---|---|---|
| `build` | Build and unit tests | `./gradlew build`, rapports de tests, artefact `rago-combat-engine`, vérifie que les deux lanceurs fixent les mêmes téléchargements et la somme de PacketEvents contre sa release GitHub, assemble l'artefact **`rago-serveur-de-test`** |
| `kb-recorder` | KB recorder mod (Forge 1.8.9) | artefact `rago-kb-recorder` |
| `kb-recorder-e2e` | KB recorder end-to-end test | client 1.8.9 réel sous affichage virtuel |
| `control-test` | KB control test (Java 8, 21) | [[Tests et bots]] |
| `lobby-test` | Lobby and sumo test (Java 8, 21) | |
| `arena-test` | Arena reset and lobby visibility test (Java 21) | ajouté par la PR #47 |
| `billboard-test` | Billboard test | |
| `local-server` | Local test server (ubuntu, windows × Java 8, 21) | `needs: build` ; démarre deux fois le dossier assemblé comme un joueur : `lancer-mac-linux.sh` (commandes tapées dans sa console, `stop` à la fin) et `lancer-windows.bat` (Windows PowerShell 5.1, serveur tué après « Done ») ; vérifie les plugins, un monde de build créé au 1er lancement et retrouvé au 2e, et la sauvegarde du 2e lancement ; avec la PR #118, cette sauvegarde doit laisser de côté `arenes`, `rago_replays` et les `bw_…` et garder `lobby` et `bw-demo` ([[Serveur de test]]) |
| `site` | Website | `npm ci`, `data:check`, lint, vitest, `build:e2e`, typecheck, Playwright, Lighthouse (≥ 90 perf, ≥ 95 accessibilité sur téléphone) |

- **Le dépôt est public depuis le 10/11** (DÉCIDÉ) : les minutes gratuites de GitHub Actions d'un dépôt privé étaient épuisées ; un dépôt public a des minutes illimitées. Conséquence : **rien de secret ne doit jamais être commité** ([[Clés et secrets]]).
- La CI n'a **aucun secret** et ne déploie rien.
- PR #10 (`claude/ci-java-25`, CI sous Java 25) : **fermée sans fusion le 26/11** (elle ne change pas le jeu ; à refaire si l'hébergeur de production tourne sous Java 25) ([[Décisions]]). La CI vérifie donc toujours Java 8 et 21 seulement. Sa description disait que le serveur de test est lancé sous Java 25, le suivi dit Java 17 : **À VÉRIFIER** ([[Serveur de test]]).
- Le récit des runs (numéros, verts ou rouges) est dans `docs/suivi-sortie-publique.md` ; l'état de la PR #47 se lit sur GitHub.
