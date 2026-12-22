---
type: technique
tags: [secrets, sécurité]
maj: 2026-12-10
---
# Clés et secrets

**Règle fixe : aucun secret (clé, mot de passe, jeton) n'est écrit dans le dépôt, ce vault, une PR, un commit ou un commentaire.** Le dépôt est **public** depuis le 10/11. Retour à [[Règles de travail]].

## Ce qui existe
| Secret | Où il va | Dans le dépôt |
|---|---|---|
| Clé d'API Hypixel | `plugins/RagoLobby/config.yml`, `hypixel.cle-api`, sur le serveur seulement | `""` |
| Clé MineSkin (facultative, account.mineskin.org/keys) | `cle-mineskin:` du lobby | `""` |
| UUID du compte Owner (mode offline) | `outils-owner.uuid` | `""` (pas un secret, mais propre au serveur) |
| Variables du site (`RAGO_SERVER_ADDRESS`…) | environnement Netlify | aucune |
| Jeton et adresse de Rago Hub (`RAGO_HUB_TOKEN` et `RAGO_HUB_URL` ; pour `hub.py`, `HUB_TOKEN` et `HUB_URL` passent avant) | variables de l'environnement cloud « Rago Hub » (`RAGO_HUB_*`, en variables simples, pas en secrets réseau : vu le 10/12) ; qui donne les `HUB_*` : À VÉRIFIER ; lus par `.claude/hooks/` | aucune ; l'adresse du Hub n'est pas écrite non plus ([[Rago Hub]]) |

- La CI n'utilise **aucun secret** et ne déploie rien.
- Pas de clés de signature dans ce projet (contrairement à Rago Optimizer : ne jamais changer les clés de signature de l'app, voir son vault).
- Futures : mots de passe MariaDB, jeton BungeeGuard, clés Tebex : à garder hors du dépôt (gestionnaire de secrets de l'hébergeur), **À DÉCIDER** avec la production ([[Hébergement et production]]).
- Si un secret a été commité par erreur : le considérer comme compromis (le dépôt est public), le révoquer et prévenir Sofiene.
