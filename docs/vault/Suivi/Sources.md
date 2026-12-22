---
type: suivi
tags: [sources]
maj: 2026-12-10
---
# Sources

D'où vient chaque information de ce vault, de la plus sûre à la moins sûre. Retour à [[Projet]].

## Dans le dépôt `kaliso-dev/network-server-rago`
- **Le code** (branche de la PR #47, `03beb92` au 28/11) et les `config.yml` / `plugin.yml` : source primaire (CONFIRMÉ). Les descriptions des PR #54 à #58 disent ce que chaque changement du 27-28/11 apporte.
- **Les README des modules** : `bukkit/rago-lobby/README.md` (1 055 l.), `bukkit/rago-bedwars/README.md` (808), `bukkit/rago-practice/README.md` (630), `tools/lobby-check/README.md` (325), `tools/local-server/README.md` (278), `combat/rago-combat-engine/README.md` (179), `site/design/README.md` (176), `tools/kb-recorder`, `kb-analyzer`, `kb-control`, `build-tools`, `site/web`, `bedwars-maps`, `combat-model`, `game-model`.
- **`docs/suivi-sortie-publique.md`** (2 559 l., sur la #47) : le plan de Sofiene du 21/11 tâche par tâche, ses listes datées, ses réponses, chaque installation (OBSERVÉ : écrit par les Claude au fil de l'eau).
- `docs/combat/knockback-1.8.8.md`, `docs/combat/mesures-hypixel.md`, `docs/combat/protocole-explosions.md`, `docs/compatibility.md`.
- L'historique git et les PR (titres, dates, auteurs).

## Modèles 3D du lobby (29/11)
Téléchargés pour les anges du lobby v2 ([[Lobby]]), gardés seulement si la licence permet un usage commercial :
- **Utilisé** : *Winged Victory of Samothrace*, scan en taille réelle par Cosmo Wenman (2013), https://www.thingiverse.com/thing:196038 (copie prise sur https://archive.org/details/thingiverse-196038, Thingiverse refusant les téléchargements automatiques) ; fichier `WingedVictory_Full_Scale_Decimated.stl` (1 960 102 triangles). Licence **CC BY** (le `LICENSE.txt` du zip : CC BY 3.0 ; la page actuelle : CC BY 4.0). Crédit demandé : « Winged Victory of Samothrace (http://www.thingiverse.com/thing:196038) by CosmoWenman is licensed under the Creative Commons - Attribution license. » **Où afficher ce crédit** (site, `/credits`...) : **À VÉRIFIER** avec Abel ([[Questions ouvertes]]).
- **Téléchargé, pas utilisé** : *Kiss of Victory* (Alfred Gilbert), scan de Scott Sayre, https://www.thingiverse.com/thing:229959 : **CC BY-SA** (une construction tirée de ce modèle devrait être partagée sous la même licence).
- **Écarté** : *Lucy* de Stanford (usage commercial interdit sans accord).
- Les fichiers sont sur le PC d'Abel dans `C:\Users\rgabe\AppData\Local\Temp\rago-analyse\models` (dossier temporaire) ; les anges en blocs sont aussi dans `sauvegarde-avant-lobby-v2-2026-11-29``/outils/angels`.

## Hors du dépôt
- **Artifacts claude.ai** (privés, sur le compte de Sofiene ; à rouvrir ou exporter avant de changer de compte) :
  - Architecture technique v1 (06/11) : https://claude.ai/artifact/JHXQTtaRJU7REysX4xrvxo ([[Plan d'architecture v1]])
  - Plan du lobby et des modes : https://claude.ai/artifact/TCFxyP3KsZsRagZhBMNPeo
  - Propositions du 23/11 (RagoBot sur la map, RagoBot qui pose des blocs, build du lobby, fireballs de Minemen) : https://claude.ai/artifact/HbZBGpwTZadVRtzdcsCyPY
  - Proposition du 25/11 (duels entre parties dans tous les modes) : https://claude.ai/artifact/KkzxkuPALJ5WkmDx915nif
  - Page « Questions du vault Rago » (commune aux projets Rago) : https://claude.ai/artifact/1mqjZuFNVqGT5JhBmG6HPk
  - Claude Docs cités par le suivi : « Proposition : Private Game, Bedwars Normal et FFA Archway » (22/11), « Étape 7 : étude du bot IA » (22/11), le doc de direction artistique du site.
- **Fichiers du projet Claude** (pas dans le dépôt) : `site-officiel/` (analyse et stratégie du site), `sortie-publique/references/lobby-reference-23-11.png` (image de référence du lobby), `serveur-de-test/install-*/` (scripts de fusion des configs). **À récupérer avant le changement de compte** : ils ne suivent pas le dépôt.
- Le PC d'Abel « FULL PC GAMER » (serveur de test, maps, données des joueurs) : [[Serveur de test]]. Ses maps sources : `C:\Users\rgabe\AppData\Local\CapCut\Videos\Server Map` (dont `Nouvelle Map\2012 bw`, la source de la map Bedwars2012) et `C:\Users\rgabe\AppData\Roaming\.rago\game\saves`.
- **Vidéo « Block Method » d'Abel** : `C:\Users\rgabe\AppData\Local\CapCut\Videos\Server Map\Nouvelle Map\Block Method.mp4` (environ 202 s) : 34 techniques numérotées avec un adversaire (#1 à #34, de 3 s à 153 s), puis un carton « All the techniques shown can be combined… », 4 « Pattern #1 » à « #4 » solo sans adversaire et une séquence finale sans titre. Source de Block Pattern Practice et de Block Method 1v1 ([[Entraînements]], [[RagoBot]]).
- Pages des plugins de fireball proposés par Abel (avis du 28/11) : spigotmc, ressource 130703 (« BedWars1058 DirectionalFireballs ») ; builtbybit, ressource 64851 (« Fireball Launcher », illisible : Cloudflare 403) ([[Boules de feu et TNT]]).
- **Rago Hub** (depuis le 26/11) : les fils de travail lancés par Abel ou le chef, leur mémoire commune et leurs comptes rendus (outil `.claude/hooks/hub.py` sur `main`). Les réponses d'Abel du 26/11 y ont été données ([[Personnes et comptes]]). Ce qu'on sait du Hub vient du code de `.claude/` et des descriptions des PR #50 à #52 ; son code à lui n'est pas dans ce dépôt ([[Rago Hub]]).
