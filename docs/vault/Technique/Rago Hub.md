---
type: technique
tags: [rago-hub, claude, hook, outils]
maj: 2026-12-22
---
# Rago Hub

Retour à [[Projet]]. Voir aussi [[Architecture]], [[Branches et PR]], [[Clés et secrets]], [[Reprendre le développement]].

**Rago Hub** lance les fils de travail de Claude sur le projet et suit ce qu'ils font, depuis le 26/11. Ce dépôt n'en contient que le côté « session Claude » : le dossier `.claude/` de `main` (PR #50 à #52), avec un **hook** qui renvoie au Hub l'activité d'un fil, et un **outil, `hub.py`**, avec lequel un fil parle au Hub. Le Hub lui-même (son code, sa machine) n'est pas dans ce dépôt. Rien de tout cela ne tourne dans le serveur Minecraft.

## En bref
| Sujet | État | Statut |
|---|---|---|
| Rôle | renvoyer au Hub les réponses et l'activité des **sessions Claude Code cloud lancées par Rago Hub** (les « fils », nommés `HUB-` suivi de 6 caractères hexadécimaux) ; donner à ces fils des commandes pour voir les autres fils, leur écrire, écrire au chef, partager une mémoire et des fichiers | CONFIRMÉ (code ; descriptions des PR #50 à #52) |
| Où dans le dépôt | `.claude/settings.json`, `.claude/hooks/rago-hub-report.py`, `.claude/hooks/hub.py` : sur `main` et sur les branches du vault ; **absents** de la branche de la PR #47 (qui contient toute la pile depuis le 22/12) | CONFIRMÉ (git, 10/12) |
| Sans Hub | aucun effet : sans `RAGO_HUB_URL` et `RAGO_HUB_TOKEN`, ou dans une session qui n'est pas un fil, le hook n'envoie rien et sort sans erreur | CONFIRMÉ (code, essayé le 10/12) |
| Qui s'en sert | Abel lance des fils depuis le Hub (ses réponses du 26/11 y ont été données) ; Sofiene y a écrit le 26/11 « l'accord d'abel suffira désormais », dans la **conversation principale**, où un « chef » coordonne les fils et relaie les messages ([[Décisions]]) | OBSERVÉ (vault du 26/11) |
| Fils dans le cloud | le 10/12, une session cloud de ce dépôt tournait dans l'environnement cloud **« Rago Hub »** : il donne `RAGO_HUB_URL` et `RAGO_HUB_TOKEN`, et son réseau n'autorise que l'hôte du Hub (en plus des registres de paquets et des serveurs MCP) | CONFIRMÉ (10/12) |
| Où tourne le Hub, où est son code, qui le maintient, à quels projets il sert | inconnu | **À VÉRIFIER** ([[Questions ouvertes]]) |

## Les fichiers
| Fichier | Rôle |
|---|---|
| `.claude/settings.json` | branche le hook sur deux événements de Claude Code : **`PostToolUse`** (après chaque outil, `matcher: "*"`, 25 s au plus) et **`Stop`** (fin d'un tour, 20 s au plus) ; les deux lancent `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/rago-hub-report.py"` |
| `.claude/hooks/rago-hub-report.py` | le hook (v3, 245 lignes, Python 3 sans dépendance) : ce qu'il envoie est décrit plus bas |
| `.claude/hooks/hub.py` | l'outil des fils (148 lignes) : ses commandes sont décrites plus bas |

Historique : PR #50 à #52, branche `rago-hub-hook` (supprimée depuis), ouvertes et fusionnées par `kaliso-dev` le 26/11 ; les commits des deux premières sont signés « Rago Hub ».
- **v1** (PR #50, fusionnée à 10h23, heure de Paris) : `Stop` seulement, la réponse du tour.
- **v2** (PR #51, 11h30) : `PostToolUse` en plus : l'activité en direct, les images, les tokens.
- **v3** (PR #52, 12h24) : la liste de tâches et le texte en cours en direct, `hub.py`, la variable `HUB_DIRECT`.

## Comment le hook reconnaît un fil
1. Il ne fait rien si `RAGO_HUB_URL` ou `RAGO_HUB_TOKEN` est vide, ou si `HUB_DIRECT` a une valeur (non vide).
2. Il cherche la marque **`[Rago Hub fil HUB-xxxxxx]`** dans les 401 premières lignes du transcript de la session (le Hub la met dans son premier message au fil). Sans marque, il n'envoie rien.
3. La clé trouvée (ou rien) est gardée dans le dossier temporaire, fichier `rago-hub-<id de session>.key` : elle n'est cherchée qu'une fois par session, au premier outil.
4. Il ne bloque jamais Claude : toute erreur est ignorée et il sort toujours avec le code 0. Après un outil, il se détache (`os.fork`) pour envoyer en arrière-plan ; là où `os.fork` n'existe pas (Windows), il envoie avant de rendre la main.

## Ce que le hook envoie au Hub
Chaque envoi est un `POST` JSON vers `RAGO_HUB_URL` suivi de `/api/hook/…`, avec le jeton en en-tête (`Authorization: Bearer`).

| Quand | Chemin | Contenu |
|---|---|---|
| après chaque outil | `/api/hook/partial` | le texte déjà écrit par Claude pendant le tour (les 20 000 derniers caractères), seulement s'il a changé (fichier `rago-hub-<id de session>.partial`) |
| après chaque outil, sauf les listes de tâches | `/api/hook/event` | le nom de l'outil et une ligne de résumé : fichier lu, écrit ou modifié ; description de la commande Bash (la commande elle-même si elle n'a pas de description, 140 caractères au plus) ; motif cherché ou listé ; adresse ouverte ; recherche web ; sous-agent ; connecteur |
| après `TodoWrite`, `TaskCreate`, `TaskUpdate` | `/api/hook/todos` | la liste de tâches (l'entrée et la réponse de l'outil) |
| après l'écriture d'une image (`.png`, `.jpg`, `.jpeg`, `.gif`, `.webp`, `.svg`, 8 Mo au plus) | `/api/hook/file` | l'image, en base64 |
| à la fin du tour | `/api/hook/report` | la réponse du tour (les 60 000 derniers caractères), l'id de la session, le modèle et les tokens du tour (entrée, sortie, cache lu, cache écrit) |

## `hub.py` : les commandes d'un fil
`python3 .claude/hooks/hub.py [--fil HUB-xxxxxx] <commande>`. Le fil vient de `--fil` ou de `HUB_FIL` ; l'adresse et le jeton viennent de `HUB_URL` et `HUB_TOKEN`, sinon de `RAGO_HUB_URL` et `RAGO_HUB_TOKEN`. Un texte peut aussi venir de l'entrée standard (`-`).

| Commande | Effet | Appel |
|---|---|---|
| `fils` | l'état de tous les fils du projet | `GET /api/hook/threads` |
| `lire HUB-xxxxxx [n]` | les derniers messages d'un fil (8 par défaut) | `GET /api/hook/thread/<fil>` |
| `envoyer HUB-xxxxxx "texte"` | confier une info ou une tâche à un autre fil | `POST /api/hook/send` |
| `chef "texte"` | écrire dans la conversation principale | `POST /api/hook/chef` |
| `memoire` | les instructions et la mémoire commune du projet | `GET /api/hook/memory` |
| `retenir "fait"` | ajouter un fait à la mémoire commune | `POST /api/hook/remember` |
| `fichiers` | les fichiers du projet et les pièces jointes | `GET /api/hook/files` |
| `telecharger <id> [dossier]` | récupérer un fichier (dans `./hub-files` par défaut) | `GET /api/hook/download/<id>` |
| `donner <chemin> ["note"]` | donner un fichier téléchargeable aux humains (50 Mo au plus) | `POST /api/hook/upload` |
| `resolu "résumé"` | marquer le fil résolu, après validation humaine | `POST /api/hook/resolve` |

Sans adresse, `hub.py` répond « Rago Hub n'est pas configuré dans cet environnement » ; sans fil, « Indique ton fil » (code 1 dans les deux cas, essayé le 10/12 sans rien envoyer).

## Variables d'environnement
Les **noms** seulement : aucune valeur n'est écrite dans le dépôt ni dans ce vault, pas même l'adresse du Hub, car le dépôt est public ([[Clés et secrets]]).

| Variable | Lue par | Rôle |
|---|---|---|
| `RAGO_HUB_URL` | le hook ; `hub.py` si `HUB_URL` manque | l'adresse du Hub |
| `RAGO_HUB_TOKEN` | le hook ; `hub.py` si `HUB_TOKEN` manque | le jeton du Hub (**secret**) |
| `HUB_URL` | `hub.py`, en priorité | l'adresse du Hub |
| `HUB_TOKEN` | `hub.py`, en priorité | le jeton du Hub (**secret**) |
| `HUB_FIL` | `hub.py` | le fil de la session (`HUB-xxxxxx`), si `--fil` n'est pas donné |
| `HUB_DIRECT` | le hook | si elle a une valeur (non vide), le hook n'envoie rien ; quelles sessions la reçoivent : **À VÉRIFIER** |
| `CLAUDE_PROJECT_DIR` | `.claude/settings.json` ; le hook (chemins relatifs) | donnée par Claude Code : la racine du projet où la session a démarré |

L'environnement cloud « Rago Hub » donne `RAGO_HUB_URL` et `RAGO_HUB_TOKEN` comme variables d'environnement (pas comme secrets réseau) ; `HUB_URL`, `HUB_TOKEN`, `HUB_FIL` et `HUB_DIRECT` n'y sont pas (10/12). Qui donne ces quatre-là, et à quelles sessions : **À VÉRIFIER**.

## Où ça tourne
- **Les fils dans le cloud** : des sessions Claude Code sur claude.ai, d'après le code (« session cloud lancée par Rago Hub », v1) et les descriptions des PR. Le 10/12, une session cloud de ce dépôt tournait dans l'environnement « Rago Hub » (environnement personnel, sans script de démarrage, réseau limité à l'hôte du Hub, aux registres de paquets et aux serveurs MCP). Ce n'était pas un fil (pas de marque) : son fichier `.key` est resté vide et le hook n'a rien envoyé.
- **Sur le PC d'Abel** : depuis le 28/11, les commits du vault sont signés « Claude (PC d'Abel) ». Ces sessions sont-elles des fils du Hub, et quelles variables reçoivent-elles : **À VÉRIFIER**.
- **Le Hub** : un serveur web (une API sous `/api/hook/`) joint en HTTPS ; sa machine, son hébergeur, son code et qui le maintient : **À VÉRIFIER**. Aucun dépôt du Hub n'est visible depuis l'accès GitHub des sessions de ce projet (10/12).

## Dépannage
- **Sur la branche de la #47 ou de la pile**, `.claude/hooks/` n'existe pas : `python3` ne trouve pas le script et sort avec le code 2 (essayé le 10/12). Claude Code montre alors l'erreur à Claude après chaque outil (vu le 26/11, [[Reprendre le développement]]) ; en fin de tour, la doc de Claude Code traite un script introuvable comme une erreur non bloquante. Piste, pas encore essayée : garder `main` dans le dossier de départ et travailler sur la branche de code dans un `git worktree` (`CLAUDE_PROJECT_DIR` reste le dossier de départ).
- Un fil dont la marque n'est pas dans le début du transcript n'est jamais suivi : la recherche est faite une seule fois, puis gardée en cache.
- Le hook copie au Hub des morceaux du travail d'un fil (chemins, commandes sans description, textes, images) : un secret tapé dans une commande partirait aussi au Hub. Comme partout, aucun secret dans une commande ([[Règles de travail]]).

## Questions ouvertes
Préparées le 10/12 dans [[Questions ouvertes]] : à quoi sert Rago Hub et pour quels projets ; où il tourne et où est son code ; quelles sessions reçoivent `HUB_DIRECT` et les variables `HUB_*`.
