#!/usr/bin/env node
/**
 * Imports what the website shows of the game: the categories and modes, the ranked divisions and
 * season, the ranks sold on the web store, the starter pack, the cosmetics, the events and the
 * rules. The sources are the files of the plugins, the lobby's config.yml first, so that the site
 * never says something the server does not do. The result, src/data/game.json, is committed: a
 * change of the game shows in the review of the site. `--check` fails when it is not up to date.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { parse } from 'yaml';

const HERE = path.dirname(fileURLToPath(import.meta.url));
export const REPO = path.resolve(HERE, '../../..');
export const OUTPUT = path.resolve(HERE, '../src/data/game.json');

/** The files read, from the root of the repository. */
export const SOURCES = {
  lobbyConfig: 'bukkit/rago-lobby/src/main/resources/config.yml',
  cosmetics: 'bukkit/rago-lobby/src/main/java/gg/rago/lobby/Cosmetic.java',
  bedwarsConfig: 'bukkit/rago-bedwars/src/main/resources/config.yml',
  practicePlugin: 'bukkit/rago-practice/src/main/java/gg/rago/practice/RagoPractice.java',
  practiceConfig: 'bukkit/rago-practice/src/main/resources/config.yml',
  sumoHost: 'bukkit/rago-practice/src/main/java/gg/rago/practice/SumoHost.java',
  bedRush: 'bukkit/rago-practice/src/main/java/gg/rago/practice/BedRush.java',
  ghostRace: 'bukkit/rago-practice/src/main/java/gg/rago/practice/GhostRace.java',
  ascent: 'bukkit/rago-practice/src/main/java/gg/rago/practice/AscentRun.java',
  eventGame: 'bukkit/rago-practice/src/main/java/gg/rago/practice/EventGame.java',
  gadgets: 'bukkit/rago-lobby/src/main/java/gg/rago/lobby/LobbyGadgets.java',
  blockFight: 'bukkit/rago-practice/src/main/java/gg/rago/practice/BlockFight.java',
  blockArena: 'bukkit/rago-practice/src/main/java/gg/rago/practice/BlockArena.java',
  blockClutch: 'bukkit/rago-practice/src/main/java/gg/rago/practice/ClutchTraining.java',
  timedBridge: 'bukkit/rago-practice/src/main/java/gg/rago/practice/BridgeTraining.java',
  parties: 'bukkit/rago-lobby/src/main/java/gg/rago/lobby/PartyBook.java',
  topBridge: 'bukkit/rago-bedwars/src/main/java/gg/rago/bedwars/TopBridgeGame.java',
};

/** The 16 colours of Minecraft 1.8, by their code (&0 to &f). */
export const COLOURS = {
  0: '#000000', 1: '#0000AA', 2: '#00AA00', 3: '#00AAAA', 4: '#AA0000', 5: '#AA00AA', 6: '#FFAA00', 7: '#AAAAAA',
  8: '#555555', 9: '#5555FF', a: '#55FF55', b: '#55FFFF', c: '#FF5555', d: '#FF55FF', e: '#FFFF55', f: '#FFFFFF',
};

/**
 * A text of the game cut where its colour changes: "&bTrain alone&7, at your &bown pace" gives
 * three segments. As in 1.8, a colour code also ends the bold.
 */
export function segments(text) {
  const out = [];
  let colour = null;
  let bold = false;
  let buffer = '';
  const flush = () => {
    if (buffer) {
      out.push(bold ? { text: buffer, colour, bold: true } : { text: buffer, colour });
      buffer = '';
    }
  };
  for (let i = 0; i < text.length; i++) {
    const code = text[i + 1]?.toLowerCase();
    if ((text[i] === '&' || text[i] === '§') && code && /[0-9a-fk-or]/.test(code)) {
      flush();
      if (COLOURS[code]) {
        colour = COLOURS[code];
        bold = false;
      } else if (code === 'l') {
        bold = true;
      } else if (code === 'r') {
        colour = null;
        bold = false;
      }
      i++;
      continue;
    }
    buffer += text[i];
  }
  flush();
  return out;
}

/** The text without its colour codes. */
export const plain = (text) => segments(text).map((s) => s.text).join('');

/** The lines of an item's lore, as one paragraph. */
const paragraph = (lines = []) => lines.map(plain).join(' ').replace(/\s+/g, ' ').trim();

/** The perks of a rank: the lore cuts a long one in two lines, the first ending with a comma. */
function perks(lines = []) {
  const out = [];
  for (const line of lines.map(plain)) {
    if (out.length > 0 && out[out.length - 1].endsWith(',')) {
      out[out.length - 1] += ' ' + line;
    } else {
      out.push(line);
    }
  }
  return out;
}

/** The first colour of a text of the game ("&b", "&6&lRBW Modes"), or null. */
const colourOf = (text) => {
  const code = /[&§]([0-9a-f])/i.exec(String(text ?? ''));
  return code ? COLOURS[code[1].toLowerCase()] : null;
};

const read = (file) => readFileSync(path.join(REPO, file), 'utf8');

/** The first group of a pattern in a file of the game; throws if the code no longer has it. */
function found(source, pattern) {
  const match = pattern.exec(read(SOURCES[source]));
  if (!match) {
    throw new Error(`no ${pattern} in ${SOURCES[source]}`);
  }
  return match[1];
}

const number = (source, pattern) => Number(found(source, pattern));

/** A setting of a training, setting("Knockback", 1, 5, 3): its lowest and highest values. */
function settingRange(source, name) {
  const match = new RegExp(`setting\\("${name}", (\\d+), (\\d+), \\d+\\)`).exec(read(SOURCES[source]));
  if (!match) {
    throw new Error(`no setting ${name} in ${SOURCES[source]}`);
  }
  return { min: Number(match[1]), max: Number(match[2]) };
}

/** The Rago Points the Daily Chest gives (coffre-du-jour.recompenses: "100-200" or 250): the least and the most. */
function dailyChestPoints(chest) {
  const ranges = Object.values(chest?.recompenses ?? {})
    .filter((reward) => reward['rago-points'] != null)
    .map((reward) => String(reward['rago-points']).split('-').map((part) => Number(part.trim())));
  if (!ranges.length || ranges.some((range) => range.some((value) => !Number.isInteger(value)))) {
    throw new Error('no Rago Points in coffre-du-jour.recompenses of the lobby config');
  }
  return { min: Math.min(...ranges.map((range) => range[0])), max: Math.max(...ranges.map((range) => range[range.length - 1])) };
}

/** "4.99€" gives 4.99. */
function amount(price) {
  const match = /(\d+(?:[.,]\d+)?)/.exec(String(price));
  if (!match) {
    throw new Error(`no amount in the price "${price}"`);
  }
  return Number(match[1].replace(',', '.'));
}

/**
 * A ranked duel of the practice plugin, on the host of its mode of Solo: alsoRanked(..., "ranked-boxing");
 * or another size of a mode, on the host of the mode: alsoSize(..., "fireball-knockback-2v2");
 */
const RANKED_TWIN = /(?:alsoRanked|alsoSize)\([^;]*?,\s*"([a-z0-9-]+)"\);/g;

/** The modes each plugin runs: the Bed Wars plugin by its config, the practice plugin by its code. */
function plugins(lobby) {
  const bedwars = new Set(Object.keys(parse(read(SOURCES.bedwarsConfig)).modes ?? {}));
  const practiceCode = read(SOURCES.practicePlugin);
  // register("id", ...); the timed bridge on a real map: registerMapBridge(config, "id", ...)
  const practice = new Set([...practiceCode.matchAll(/(?:register|registerMapBridge\(config,)\s*\(?"([a-z0-9-]+)"/g)].map((m) => m[1]));
  // the ranked duels (plan 3.7), played by the hosts of their modes of Solo: alsoRanked(host, "id");
  // the other sizes of the Fireball Fight, by its host: alsoSize(host, "id")
  for (const twin of practiceCode.matchAll(RANKED_TWIN)) {
    practice.add(twin[1]);
  }
  // the sumo and the ranked sumo
  for (const sumo of read(SOURCES.sumoHost).matchAll(/MODE_ID\s*=\s*"([a-z0-9-]+)"/g)) {
    practice.add(sumo[1]);
  }
  // Bed Rush (Abel, 6/12), registered by registerBedRush(config) under its MODE_ID
  for (const rush of read(SOURCES.bedRush).matchAll(/MODE_ID\s*=\s*"([a-z0-9-]+)"/g)) {
    practice.add(rush[1]);
  }
  // Ghost Ranked (Abel's list of new modes, item 5), registered under GhostRace.MODE_ID
  for (const ghost of read(SOURCES.ghostRace).matchAll(/MODE_ID\s*=\s*"([a-z0-9-]+)"/g)) {
    practice.add(ghost[1]);
  }
  // Ascent and Ascent Duo (the advanced list of modes, item 9), registered under AscentRun.SOLO and DUO
  for (const ascent of read(SOURCES.ascent).matchAll(/\b(?:SOLO|DUO)\s*=\s*"([a-z0-9-]+)"/g)) {
    practice.add(ascent[1]);
  }
  for (const kind of read(SOURCES.eventGame).matchAll(/^\s*[A-Z_]+\("([a-z0-9-]+)",/gm)) {
    practice.add('event-' + kind[1]);
  }
  const of = (id) => {
    const found = [];
    if (bedwars.has(id)) found.push('bedwars');
    if (practice.has(id)) found.push('practice');
    return found;
  };
  // a private game plays the modes of its list (parties-privees), with the party
  const privateGames = privateRoutes(lobby);
  return (id) => {
    if (privateGames[id]) {
      return [...new Set(privateGames[id].flatMap(of))];
    }
    return of(id);
  };
}

/**
 * The modes each private game plays: those of its list in parties-privees (the size follows the
 * party), and for those whose players choose their teams (parties-privees-equipes: Bedwars
 * Normal) the modes of their maps (cartes:).
 */
function privateRoutes(lobby) {
  const routes = { ...(lobby['parties-privees'] ?? {}) };
  for (const [id, room] of Object.entries(lobby['parties-privees-equipes'] ?? {})) {
    routes[id] = room.cartes ?? [];
  }
  return routes;
}

/**
 * The format shown for a mode: its own (format:, 1v3 for one attacker against three), else 1v1 to
 * 4v4 for two teams; else solo, or free for all in the arenas.
 */
function format(mode) {
  if (mode.format) {
    return String(mode.format);
  }
  const teams = mode.equipes ?? 1;
  const size = mode['joueurs-par-equipe'] ?? 1;
  if (teams === 2) {
    return `${size}v${size}`;
  }
  if (teams > 2) {
    return Array(teams).fill(size).join('v');
  }
  return mode.categorie === 'arenes' || mode.cache ? 'FFA' : 'Solo';
}

function cosmetics(lobby) {
  const overrides = lobby.boutique ?? {};
  const found = [];
  const pattern =
    /new Cosmetic\("([a-z0-9-]+)", Type\.(TRAIL|KILL|WIN), "([^"]+)", Material\.(\w+), Effect\.\w+, ([\d_]+), (\d+)(, true)?\)/g;
  for (const [, id, type, name, icon, price, level, premium] of read(SOURCES.cosmetics).matchAll(pattern)) {
    const override = overrides[id] ?? {};
    found.push({
      id,
      type: type.toLowerCase(),
      name,
      icon,
      price: override.prix ?? Number(price.replace(/_/g, '')),
      level: override.niveau ?? Number(level),
      premium: Boolean(premium),
    });
  }
  if (found.length === 0) {
    throw new Error(`no cosmetic found in ${SOURCES.cosmetics}`);
  }
  return found;
}

export function buildGameData() {
  const lobby = parse(read(SOURCES.lobbyConfig));
  const practiceConfig = parse(read(SOURCES.practiceConfig));
  const pluginsOf = plugins(lobby);
  const catalog = cosmetics(lobby);
  const cosmetic = (id) => {
    const found = catalog.find((c) => c.id === id);
    if (!found) {
      throw new Error(`no cosmetic ${id} in ${SOURCES.cosmetics}`);
    }
    return { id: found.id, type: found.type, name: found.name };
  };

  // a mode out of the selector (cache: true) whose kit others play (kit-de:) only holds it: not a
  // mode of its own on the site; one in the selector (Lobby Fight FFA, whose kit the 1v1 plays) is
  const kitHolders = new Set(Object.values(lobby.modes).map((mode) => mode['kit-de'])
    .filter((id) => id && lobby.modes[id]?.cache === true));
  // the sizes of a private game whose players choose their teams (parties-privees-equipes: the 4s
  // and 2s of Bedwars Normal), out of the selector too: played only from it, not modes of their own;
  // so is the game of a private game whose size follows the party (parties-privees) out of the
  // selector (the game of FFA Archway)
  const sizeOf = {};
  for (const [room, settings] of Object.entries(lobby['parties-privees-equipes'] ?? {})) {
    for (const id of settings.cartes ?? []) {
      if (lobby.modes[id]?.cache === true) {
        sizeOf[id] = room;
      }
    }
  }
  for (const [route, targets] of Object.entries(lobby['parties-privees'] ?? {})) {
    for (const id of targets ?? []) {
      if (lobby.modes[id]?.cache === true) {
        sizeOf[id] = route;
      }
    }
  }
  // the events of /host (EventGame), out of the selector: the other modes out of it, neither an
  // event, nor a size, nor the kit of another, are no longer played from the lobby (the Bridge fight
  // out of the Duels, the owner, 29/11; 2017 Bedwars, kept for the bots of the CI): not on the site
  const eventIds = new Set([...read(SOURCES.eventGame).matchAll(/^\s*[A-Z_]+\("([a-z0-9-]+)",/gm)].map((m) => 'event-' + m[1]));
  const retired = (id, mode) => mode.cache === true && !(id in sizeOf) && !eventIds.has(id);
  const modes = Object.entries(lobby.modes).filter(([id, mode]) => !kitHolders.has(id) && !retired(id, mode)).map(([id, mode]) => ({
    id,
    name: plain(mode.nom),
    colour: colourOf(mode.nom),
    icon: mode.icone ?? null,
    category: mode.categorie,
    group: mode.groupe ?? null,
    format: format(mode),
    ranked: mode.classe === true,
    startHere: mode['commencer-ici'] === true,
    event: mode.cache === true && eventIds.has(id),
    sizeOf: sizeOf[id] ?? null,
    description: paragraph(mode.description),
    plugins: pluginsOf(id),
  }));

  // in the selector: neither an event of /host nor a size of a private game
  const inSelector = (mode) => !mode.event && mode.sizeOf == null;

  // the NPCs of the ways to play wear the skin of their category
  const npcs = Object.values(lobby.pnj ?? {});
  // the category of the parties (party: true, plan 3.7) has no modes of its own: in the compass, the
  // games of the viewer's party at its size; not a way to play of the site
  const categories = Object.entries(lobby.categories).filter(([, category]) => category.party !== true).map(([id, category]) => {
    // aussi: the modes (or groups) of other categories it shows too, after its own, as 3 Players
    // shows Red Rover of the Duels: the same modes, still in their own category
    const also = (category.aussi ?? []).flatMap((key) => {
      const wanted = String(key).trim().toLowerCase();
      return lobby.groupes?.[wanted]
        ? modes.filter((mode) => mode.group === wanted && inSelector(mode)).map((mode) => mode.id)
        : [wanted];
    });
    return {
      id,
      name: plain(category.nom),
      colour: colourOf(category.nom),
      icon: category.icone ?? null,
      slogan: segments(category.slogan),
      description: paragraph(category.description),
      skin: npcs.find((npc) => npc.categorie === id && !npc.type)?.skin ?? null,
      modes: modes.filter((mode) => mode.category === id && inSelector(mode)).length + also.length,
      also,
    };
  });

  const groups = Object.entries(lobby.groupes).map(([id, group]) => ({
    id,
    name: plain(group.nom),
    description: paragraph(group.description),
    modes: modes.filter((mode) => mode.group === id).map((mode) => mode.id),
  })).filter((group) => group.modes.length > 0);

  const rewards = lobby.saison?.recompenses ?? {};
  const divisions = Object.entries(lobby.elo.divisions).map(([name, division]) => ({
    name,
    colour: colourOf(division.couleur),
    elo: division.elo,
    win: division.victoire,
    loss: division.defaite,
    seasonReward: rewards[name] ?? 0,
  }));

  // The cosmetics a rank comes with: those of its permissions (rago.cosmetic.<id>), the rarest
  // (premium in Cosmetic.java) with the permission of LobbyGadgets, and those of the ranks it inherits.
  const premiumPermission = /PREMIUM_PERMISSION\s*=\s*"([^"]+)"/.exec(read(SOURCES.gadgets))?.[1];
  const rankCosmetics = (id, seen = new Set()) => {
    const rank = lobby.rangs[id];
    if (!rank || seen.has(id)) {
      return [];
    }
    seen.add(id);
    const permissions = rank.permissions ?? [];
    const own = permissions
      .filter((permission) => permission.startsWith('rago.cosmetic.'))
      .map((permission) => permission.slice('rago.cosmetic.'.length));
    const rarest = permissions.includes(premiumPermission) ? catalog.filter((c) => c.premium).map((c) => c.id) : [];
    return [...new Set([...rarest, ...own, ...(rank.herite ? rankCosmetics(rank.herite, seen) : [])])];
  };

  // the ranks of the web store, the lowest first (VIP, then PREMIUM+), as the shop shows them
  const ranks = Object.entries(lobby.rangs)
    .filter(([, rank]) => rank['boutique-en-ligne'] === true && rank.staff !== true)
    .reverse()
    .map(([id, rank]) => {
      const prefix = String(rank.prefixe).replace('{+}', '+');
      return {
        id,
        name: plain(prefix).trim().replace(/^\[(.*)\]$/, '$1'),
        prefix: segments(prefix.trim()),
        colour: colourOf(rank.couleur),
        price: rank['prix-en-ligne'],
        priceAmount: amount(rank['prix-en-ligne']),
        inherits: rank.herite ?? null,
        xpBoost: rank['boost-xp'] ?? 1,
        perks: perks(rank.avantages),
        cosmetics: rankCosmetics(id).map(cosmetic),
      };
    });

  const pack = lobby['pack-depart'];
  const starterPack = {
    name: plain(pack.nom),
    price: pack.prix,
    regularPrice: pack['prix-normal'] ?? pack.prix,
    currency: pack.devise,
    ragoPoints: pack['rago-points'] ?? 0,
    xpBoosters: pack.boosters ?? 0,
    pointsBoosters: pack['boosters-pieces'] ?? 0,
    cosmetics: (pack.cosmetiques ?? []).map(cosmetic),
  };

  // the kits of Attack and Defense, as the menu before each round shows them
  const attackDefense = parse(read(SOURCES.bedwarsConfig))['attaque-defense'] ?? {};
  const roundKit = (kit) => ({ name: plain(kit.nom), icon: kit.icone, description: paragraph(kit.description) });

  const events = practiceConfig.evenements ?? {};
  const automatic = events.automatiques ?? {};

  // the block trainings and duels, by the constants of their classes
  const presets = [...read(SOURCES.blockClutch).matchAll(/preset\("([^"]+)"/g)].map((m) => m[1]);
  const distances = found('timedBridge', /DISTANCES = \{([\d, ]+)\}/).split(',').map(Number);
  const blockPlacement = {
    voidBonus: number('blockFight', /VOID_BONUS = (\d+)/),
    arenaBlockSeconds: number('blockArena', /DECAY_TICKS = (\d+)/) / 20,
    clutch: {
      knockback: settingRange('blockClutch', 'Knockback'),
      hits: settingRange('blockClutch', 'Hits'),
      presets,
    },
    timedBridge: {
      distances,
      // straight or diagonal, flat or uphill
      courses: distances.length * 4,
      secondsPerBlock: number('timedBridge', /LIMIT_MS_PER_BLOCK = (\d+)L/) / 1000,
    },
  };

  // the parties and their private games
  const privateGames = {
    partyMax: number('parties', /MAX_SIZE = (\d+)/),
    topBridgeMinutes: number('topBridge', /PRACTICE_MINUTES = (\d+)/),
    topBridgeBlockSeconds: number('topBridge', /DECAY_SECONDS = (\d+)/),
    modes: privateRoutes(lobby),
    // the seconds the players of a party have to choose their teams (Bedwars Normal)
    teamChoiceSeconds: Object.fromEntries(
      Object.entries(lobby['parties-privees-equipes'] ?? {}).map(([id, room]) => [id, room['compte-a-rebours'] ?? 20]),
    ),
  };

  return {
    _generated: 'by scripts/import-game-data.mjs from the files of the plugins: do not edit, run npm run data',
    sources: Object.values(SOURCES),
    server: {
      title: plain(lobby.titre),
      slogan: plain(lobby.tab?.haut?.[1] ?? ''),
    },
    categories,
    groups,
    modes,
    ranked: {
      queue: {
        startGap: lobby.file['ecart-elo-initial'],
        gapStep: lobby.file['ecart-elo-pas'],
        gapEverySeconds: lobby.file['ecart-elo-secondes'],
        maxGap: lobby.file['ecart-elo-max'],
        leavePenaltyMinutes: lobby.file['abandon-classe-minutes'],
      },
      mvpBonus: lobby.elo['bonus-mvp'] ?? 0,
      divisions,
    },
    season: {
      number: lobby.saison.numero,
      name: lobby.saison.nom,
      end: lobby.saison.fin ? String(lobby.saison.fin) : null,
    },
    ranks,
    starterPack,
    cosmetics: catalog,
    ragoPoints: {
      win: lobby['rago-points'].victoire,
      loss: lobby['rago-points'].defaite,
      kill: lobby['rago-points'].kill,
      daily: dailyChestPoints(lobby['coffre-du-jour']),
    },
    events: {
      automatic: automatic.actif === true,
      everyMinutes: automatic.minutes ?? null,
      lobbyPlayers: automatic['joueurs-lobby'] ?? null,
      maxPlayers: events['joueurs-max'] ?? null,
    },
    attackDefense: {
      protection: attackDefense.protection ?? 2,
      attack: (attackDefense['kits-attaque'] ?? []).map(roundKit),
      defense: (attackDefense['kits-defense'] ?? []).map(roundKit),
    },
    blockPlacement,
    privateGames,
    pointsToWin: practiceConfig['points-pour-gagner'] ?? {},
    replays: {
      active: lobby.replays?.actif === true,
      days: lobby.replays?.jours ?? null,
    },
    rules: (lobby.liens?.regles ?? []).slice(1).map(plain).map((rule) => rule.replace(/^\d+\.\s*/, '')),
  };
}

const serialise = (data) => JSON.stringify(data, null, 2) + '\n';

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const fresh = serialise(buildGameData());
  if (process.argv.includes('--check')) {
    let current = '';
    try {
      current = readFileSync(OUTPUT, 'utf8');
    } catch {
      // missing: not up to date
    }
    if (current !== fresh) {
      console.error('src/data/game.json is not up to date with the files of the game: run npm run data in site/web.');
      process.exit(1);
    }
    console.log('src/data/game.json is up to date.');
  } else {
    writeFileSync(OUTPUT, fresh);
    console.log(`Wrote ${path.relative(process.cwd(), OUTPUT)}.`);
  }
}
