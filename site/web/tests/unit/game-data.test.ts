import { readFileSync } from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';
import { parse } from 'yaml';
import { buildGameData, REPO, SOURCES } from '../../scripts/import-game-data.mjs';
import { categoryOf, game, modeOf, modesShownIn } from '@/lib/game';

/**
 * What the site shows of the game must be what the game does. These tests read the files of the
 * plugins again, on their own, and compare them with src/data/game.json.
 */
const read = (file: string) => readFileSync(path.join(REPO, file), 'utf8');
const lobby = parse(read(SOURCES.lobbyConfig));

describe('the game data', () => {
  it('is up to date with the files of the plugins (npm run data)', () => {
    expect(game).toEqual(JSON.parse(JSON.stringify(buildGameData())));
  });

  it('shows only the ranks sold on the web store, at the price of the config', () => {
    const sold = Object.entries<Record<string, unknown>>(lobby.rangs).filter(
      ([, rank]) => rank['boutique-en-ligne'] === true,
    );
    expect(game.ranks.map((rank) => rank.id).sort()).toEqual(sold.map(([id]) => id).sort());
    for (const rank of game.ranks) {
      const config = lobby.rangs[rank.id];
      expect(config.staff, `${rank.id} is a staff rank`).not.toBe(true);
      expect(rank.price).toBe(config['prix-en-ligne']);
      expect(String(config['prix-en-ligne'])).toContain(rank.priceAmount.toFixed(2));
    }
  });

  it('never shows a staff rank', () => {
    const staff = Object.entries<Record<string, unknown>>(lobby.rangs)
      .filter(([, rank]) => rank.staff === true)
      .map(([id]) => id);
    expect(staff.length).toBeGreaterThan(0);
    for (const id of staff) {
      expect(game.ranks.some((rank) => rank.id === id)).toBe(false);
    }
  });

  it('shows the starter pack as the config sells it', () => {
    const pack = lobby['pack-depart'];
    expect(game.starterPack.price).toBe(pack.prix);
    expect(game.starterPack.ragoPoints).toBe(pack['rago-points']);
    expect(game.starterPack.xpBoosters).toBe(pack.boosters);
    expect(game.starterPack.pointsBoosters).toBe(pack['boosters-pieces']);
    expect(game.starterPack.cosmetics.map((c) => c.id)).toEqual(pack.cosmetiques);
    // no fake discount: the regular price is the price unless the config says otherwise
    expect(game.starterPack.regularPrice).toBe(pack['prix-normal'] ?? pack.prix);
  });

  it('gives each cosmetic a real entry of Cosmetic.java', () => {
    const declared = new Set([...read(SOURCES.cosmetics).matchAll(/new Cosmetic\("([a-z0-9-]+)"/g)].map((m) => m[1]));
    expect(declared.size).toBe(game.cosmetics.length);
    const shown = [...game.starterPack.cosmetics, ...game.ranks.flatMap((rank) => rank.cosmetics)];
    for (const cosmetic of shown) {
      expect(declared.has(cosmetic.id), cosmetic.id).toBe(true);
    }
  });

  it('has the 11 divisions of the config, each with its threshold and its gains', () => {
    const divisions = Object.entries<Record<string, number>>(lobby.elo.divisions);
    expect(game.ranked.divisions).toHaveLength(11);
    expect(game.ranked.divisions.map((d) => d.name)).toEqual(divisions.map(([name]) => name));
    game.ranked.divisions.forEach((division, i) => {
      const config = divisions[i]![1];
      expect(division.elo).toBe(config.elo);
      expect(division.win).toBe(config.victoire);
      expect(division.loss).toBe(config.defaite);
      expect(division.win).toBeGreaterThan(0);
      expect(division.loss).toBeGreaterThan(0);
      expect(division.colour).toMatch(/^#[0-9A-F]{6}$/i);
      if (i > 0) {
        expect(division.elo).toBeGreaterThan(game.ranked.divisions[i - 1]!.elo);
      }
    });
    expect(game.ranked.divisions[0]!.elo).toBe(0);
  });

  it('runs each mode shown in exactly one plugin, which really has it', () => {
    const bedwars = new Set(Object.keys(parse(read(SOURCES.bedwarsConfig)).modes));
    const practice = read(SOURCES.practicePlugin);
    const sumo = read(SOURCES.sumoHost);
    const bedRush = read(SOURCES.bedRush);
    const ghostRace = read(SOURCES.ghostRace);
    const ascent = read(SOURCES.ascent);
    const events = read(SOURCES.eventGame);
    const hosts = (plugin: string, id: string): boolean =>
      plugin === 'bedwars'
        ? bedwars.has(id)
        : practice.includes(`register("${id}"`) ||
          // the timed bridge on a real map (Abel, 4/12)
          practice.includes(`registerMapBridge(config, "${id}"`) ||
          // a ranked duel (plan 3.7), on the host of its mode of Solo; another size of the Fireball
          // Fight, on the host of its 1v1v1
          new RegExp(`(?:alsoRanked|alsoSize)\\([^;]*?,\\s*"${id}"\\);`).test(practice) ||
          sumo.includes(`MODE_ID = "${id}"`) ||
          // Bed Rush (Abel, 6/12), registered under its MODE_ID
          bedRush.includes(`MODE_ID = "${id}"`) ||
          // Ghost Ranked (Abel's list of new modes, item 5), registered under its MODE_ID
          ghostRace.includes(`MODE_ID = "${id}"`) ||
          // Ascent and its duo (the advanced list of modes, item 9), registered under AscentRun.SOLO and DUO
          new RegExp(`\\b(?:SOLO|DUO) = "${id}";`).test(ascent) ||
          (id.startsWith('event-') && events.includes(`("${id.slice('event-'.length)}",`));
    // a private game plays the modes of its list, with the party; Bedwars Normal those of its maps
    const privateGames: Record<string, string[]> = { ...(lobby['parties-privees'] ?? {}) };
    for (const [id, room] of Object.entries<{ cartes?: string[] }>(lobby['parties-privees-equipes'] ?? {})) {
      privateGames[id] = room.cartes ?? [];
    }
    // a hidden mode whose kit others play (kit-de:) only holds that kit: not a mode of the site;
    // one in the selector (Lobby Fight FFA, whose kit the 1v1 plays) is a mode of its own
    const configModes: Record<string, Record<string, unknown>> = lobby.modes;
    const kitHolders = new Set(
      Object.values(configModes)
        .map((mode) => mode['kit-de'])
        .filter((id) => id && configModes[String(id)]?.cache === true),
    );
    expect(kitHolders.has('invis-practice') && kitHolders.has('bed-break-simulator')).toBe(true);
    expect(kitHolders.has('lobby-fight-ffa'), 'Lobby Fight FFA is played from the selector').toBe(false);
    // a hidden mode that is neither an event of /host nor a size of a private game is no longer
    // played from the lobby: not on the site either
    const sizes = new Set<string>([
      ...Object.values<{ cartes?: string[] }>(lobby['parties-privees-equipes'] ?? {}).flatMap((room) => room.cartes ?? []),
      ...Object.values<string[]>(lobby['parties-privees'] ?? {}).flat(),
    ]);
    // the Rago Cup's copies of our modes (cup-...): hidden, played only in the cup (/cup), not modes of the site
    const cup = Object.keys(configModes).filter((id) => id.startsWith('cup-'));
    expect(cup.every((id) => configModes[id]?.cache === true), 'the modes of the Rago Cup are hidden').toBe(true);
    const retired = Object.keys(configModes).filter(
      (id) => configModes[id]?.cache === true && !kitHolders.has(id) && !id.startsWith('event-') && !sizes.has(id)
        && !cup.includes(id),
    );
    // out of the menus on 8/12 (Abel): Bed fight Handicap, Eco Rounds, Battle Rush+ 2v2 and MLG Rush+ 2v2 (their 1v1
    // hold their kits), Pillar Race, Bed Wars Challenges, RBW Scenarios
    expect(retired.sort()).toEqual(['battle-rush-2v2', 'bedwars-challenges-1v1', 'bedwars-challenges-2v2', 'bridge-fight-1v1',
      'bridge-fight-2v2', 'eco-fixed-budget-1v1', 'eco-rounds-1v1', 'eco-rounds-2v2', 'fast-bedwars-1v1', 'fast-bedwars-2v2',
      'handicap-bed-fight-1v1', 'handicap-bed-fight-2v2', 'handicap-draft-bed-fight-1v1', 'mlg-rush-2v2', 'pillar-race-1v1',
      'rbw-scenarios', 'rush-defense-solo']);
    const shown = Object.keys(configModes).filter((id) => !kitHolders.has(id) && !retired.includes(id) && !cup.includes(id));
    expect(game.modes.map((mode) => mode.id).sort()).toEqual(shown.sort());
    for (const mode of game.modes) {
      expect(mode.plugins, mode.id).toHaveLength(1);
      const plugin = mode.plugins[0]!;
      for (const id of privateGames[mode.id] ?? [mode.id]) {
        expect(hosts(plugin, id), `${mode.id}: ${id} in ${plugin}`).toBe(true);
      }
    }
  });

  it('counts the modes of each category as the compass shows them', () => {
    for (const category of game.categories) {
      const modes = modesShownIn(category);
      expect(category.modes).toBe(modes.length);
      expect(category.modes).toBeGreaterThan(0);
      for (const id of category.also) {
        // the modes it shows too keep their own category
        expect(modeOf(id).category, id).not.toBe(category.id);
      }
    }
    // 3 Players, in the compass only: Red Rover of the Duels, the 1v2 in turn and Chase (Abel, 29/11), the 1v2 of the RBW modes
    const three = categoryOf('trois-joueurs');
    // the modes of 29/11 last (Abel, 4/12), the two with RagoBot at the very end (Abel, 6/12)
    expect(three.also).toEqual(['red-rover-sumo', 'red-rover-block-edit', 'red-rover-block-placement', 'red-rover-top-bridge',
      'red-rover-top-bed-fight', 'bed-fight-1v2', 'clutch-scenario-1v2', 'invis-practice-1v2', 'bed-break-simulator-1v2',
      'top-bed-fight-1v2', 'block-fight-1v2', 'chase-1v2', 'juggernaut', 'top-bridge-rotation-2v2',
      'block-fight-rotation-2v2']);
    // Double, in the compass only: every game in 2v2 (Abel, 29/11, in place of Party), none of Fun Practice;
    // Swap Bed fight in 1v3 only (Abel, 2/12)
    // the most played first, the modes of 2/12 last (Abel, 4/12), then RBW Roles and Rush to Mid (5/12); the 2v2 of the
    // modes out of the menus left (Abel, 8/12); Tower Fast 2v2 (Abel, 12/12: « jouable en 1v1 et double »), then Fireball Royale 2v2,
    // then the Battle Royale Duo (12/12), then Bed Hunt 2v2 (Abel, 12/12), then Rail Rush 2v2 (Abel, 12/12), then Breach 2v2 (16/12),
    // then Pick & Ban Bed Fight 2v2, then Sky Claim 2v2, then Chained 2v2, then Sky Heist Duo, then Protect Our Base 2v2 (21/12), then Bot Lanes 2v2
    expect(categoryOf('double').also).toEqual(['ranked-2v2', 'top-bridge-2v2', 'bed-fight-2v2', 'block-fight-2v2', 'skyrise-2v2',
      'skyrise-resources-2v2', 'first-rush-duo', 'first-rush-full-duo', 'attack-defense-2v2', 'rising-void-2v2',
      'emerald-rush-2v2', 'rbw-roles-2v2', 'rush-to-mid-2v2', 'tower-fast-2v2',
      'fireball-royale-2v2', 'battle-royale-duo', 'bed-hunt-2v2', 'rail-rush-2v2', 'breach-2v2',
      'pick-ban-bed-fight-2v2', 'sky-claim-2v2', 'chained-2v2', 'sky-heist-duo', 'protect-our-base-2v2',
      'bot-lanes-2v2']);
    // 1v3 (Abel, 8/12: « Décaler dans la catégorie 1v3 »): Swap Bed fight 1v3, its own, and the 1v3 of the RBW modes
    expect(modeOf('swap-bed-fight-1v3').category).toBe('un-contre-trois');
    expect(categoryOf('un-contre-trois').also).toEqual(['clutch-scenario-1v3', 'invis-practice-1v3', 'bed-break-simulator-1v3']);
    expect(game.categories.map((category) => category.id)).not.toContain('party');
    const events = game.modes.filter((mode) => mode.event);
    expect(events.every((mode) => lobby.modes[mode.id].cache === true)).toBe(true);
    // the events are those of /host only; a mode out of the selector for good is not on the site
    // (the Bridge fight out of the Duels, the owner, 29/11; 2017 Bedwars, kept for the bots of the CI)
    expect(events.map((mode) => mode.id)).toEqual(['event-sumo', 'event-brackets', 'event-lms']);
    // Rush Defense out of the menus for now (Abel, 4/12), Fireball Lab out (Abel, 6/12), seven modes out (Abel, 8/12)
    for (const gone of ['bridge-fight-1v1', 'bridge-fight-2v2', 'fast-bedwars-1v1', 'fast-bedwars-2v2', 'rush-defense-solo',
      'fireball-lab', 'handicap-bed-fight-1v1', 'eco-rounds-1v1', 'battle-rush-1v1', 'mlg-rush-1v1', 'pillar-race-1v1',
      'bedwars-challenges-1v1', 'rbw-scenarios']) {
      expect(game.modes.some((mode) => mode.id === gone), gone).toBe(false);
    }
    // its ranked one left too (the owner, 29/11)
    expect(game.modes.some((mode) => mode.id === 'ranked-bridge-fight-1v1')).toBe(false);
    // the 4s and 2s of Bedwars Normal: hidden too, but no events, played only from Bedwars Normal
    for (const size of ['bedwars-normal-4s', 'bedwars-normal-2s']) {
      expect(modeOf(size).event, size).toBe(false);
      expect(modeOf(size).sizeOf, size).toBe('bedwars-normal');
    }
  });

  it('gives each category the skin of its NPC in the lobby, and the skin is rendered', () => {
    // the NPC of FUN PRACTICE has its own skin since 22/11 (fun), Ranked has its NPC since 23/11
    // (ranked); 3 Players is in the compass only, without NPC (the owner's choice, 21/11): no picture;
    // nor Double (Abel, 29/11: every game in 2v2, in place of Party), nor 1v3 (Abel, 8/12)
    const withoutSkinYet = ['trois-joueurs', 'un-contre-trois', 'double'];
    for (const category of game.categories) {
      if (withoutSkinYet.includes(category.id)) {
        expect(category.skin, category.id).toBeNull();
        continue;
      }
      expect(category.skin, category.id).not.toBeNull();
      const skin = readFileSync(path.join(REPO, 'site/web/public/skins', `${category.skin}.png`));
      expect(skin.subarray(1, 4).toString()).toBe('PNG');
    }
  });
});
