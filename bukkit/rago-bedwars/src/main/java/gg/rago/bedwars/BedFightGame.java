package gg.rago.bedwars;

import gg.rago.game.LoneRotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bed Fight, 1v1 or 2v2, as on Minemen: two islands face to face, each with its bed under the
 * defense the map has on it (wood and end stone on the owner's Bed Fight map), which the players
 * break as in a game. No forge, no shop, no upgrade, no diamond: everyone has the mode's kit (the
 * lobby's kit editor; else a stone sword, a wooden pickaxe and axe, shears and two stacks of wool)
 * in leather armour of their colour, at each life. A player comes back while their bed stands,
 * {@value #RESPAWN_SECONDS} seconds after a death at most, with the kit where they had put each
 * item of it in this game (their hotbar as they arranged it during the game, not the lobby's one
 * again), and for {@value BedwarsGame#SPAWN_PROTECTION_MILLIS} ms no enemy can hurt them, unless
 * they hit one first (as in every mode); the last team standing wins. The beds go at {@value #BEDS_GONE_SECONDS} seconds,
 * and the game ends in a draw at {@value #GAME_END_SECONDS}.
 *
 * <p>The 1v2 (the stuff amélioré of the plan, the owner's choice, 22/11): the three players come as
 * one side, the one who plays alone is drawn at random among them (not one of a party: friends play
 * together, as in Clutch Scenario), and has a better stuff than the two others, at each life: the
 * leggings and boots, the sword and the Protection of stuff-ameliore: in config.yml (iron, a stone
 * sword, no Protection to start: the gap is to be set in game with the owner).
 *
 * <p>In turn (Abel, 29/11: « des mods 2v2 a 3 »): when each of the three may play alone (a party
 * of 3, or three strangers; not a party of two with a stranger, who plays alone as before), the
 * 1v2 is rotation-1v2.manches-bed-fight rounds in the same copy of the map, each player alone in
 * turn ({@link LoneTurns}): a round ends as a game would (the last team standing, or nobody at
 * {@value #GAME_END_SECONDS} seconds of the round), then the map is made as it was, the beds and
 * their defense back, and the next round starts after a countdown; the most points win the game.
 * Main thread only.
 */
class BedFightGame extends BedwarsGame {

    /** The kit when the lobby has none for the mode: the materials, with their amount. */
    static final String[] KIT = {"WOOD_SWORD", "WOOD_PICKAXE", "WOOD_AXE", "SHEARS", "WOOL 64"};
    static final int BEDS_GONE_SECONDS = 600;
    static final int GAME_END_SECONDS = 900;
    /** The longest wait before a new life (reapparition-secondes when shorter). */
    static final int RESPAWN_SECONDS = 3;

    /**
     * For each player, the item each slot of their inventory held at their last death (null:
     * nothing): the next life gives the kit in the same places.
     */
    final Map<UUID, Material[]> layouts = new HashMap<>();
    /** The team of the player alone of a 1v2, with the better stuff; null in a 1v1 or 2v2. */
    private final Team strong;
    /** The rounds of a 1v2 in turn; null in a 1v1, a 2v2, or a 1v2 with a party of two. */
    private final LoneTurns turns;
    /** The countdown before a round after the first. */
    static final int ROUND_COUNTDOWN = 3;
    /** Between the end of a round and the map made again for the next one. */
    static final long BETWEEN_ROUNDS_TICKS = 60L;
    private boolean roundOver;
    /** Once the last round is over: nothing changes any more until the end. */
    private boolean over;
    private BukkitTask roundCountdown;

    BedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        this(plugin, host, instance, modeId, modeName, sides, plugin.catalog());
    }

    /** A Bed Fight whose shop sells this catalog (Eco Rounds: the shop of a first rush). */
    BedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, ShopCatalog catalog) {
        this(plugin, host, instance, modeId, modeName, sides, LoneTurns.draw(sides,
                (one, other) -> plugin.lobby().sameParty(one.getUniqueId(), other.getUniqueId()), ThreadLocalRandom.current()),
                catalog);
    }

    /**
     * A Bed Fight whose sides play as they come, never a 1v2: one side of two (a party an admin
     * started alone with /forcestart in Pick &amp; Ban) is one team, not split.
     */
    BedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, boolean asTheyCome) {
        this(plugin, host, instance, modeId, modeName, sides, asTheyCome ? new LoneTurns.Draw<>(sides, Collections.<Player>emptyList())
                : LoneTurns.draw(sides, (one, other) -> plugin.lobby().sameParty(one.getUniqueId(), other.getUniqueId()),
                        ThreadLocalRandom.current()), plugin.catalog());
    }

    private BedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, LoneTurns.Draw<Player> draw, ShopCatalog catalog) {
        super(plugin, host, instance, modeId, modeName, draw.sides, catalog);
        // a 1v2 comes as one side, split: the player alone is the first team (who plays alone in turn: not empty)
        strong = sides.size() == 1 && sides.get(0).size() >= 2 && !draw.turns.isEmpty() ? teams.get(0) : null;
        LoneRotation.Settings settings = plugin.settings().rotation().bedFight();
        if (strong != null && draw.turns.size() > 1 && settings.rounds > 1 && teams.size() == 2) {
            List<UUID> order = new ArrayList<>();
            for (Player player : draw.turns) {
                order.add(player.getUniqueId());
            }
            turns = new LoneTurns(this, order, settings);
        } else {
            turns = null;
        }
    }

    @Override
    int respawnSeconds() {
        return respawnOf(super.respawnSeconds());
    }

    /** Blocks go everywhere, the spawns too: a respawn clears its place ({@link #respawn}). */
    @Override
    boolean protectsSpawns() {
        return false;
    }

    /** Each death, killed or fallen, rings the ding for everyone in the game. */
    @Override
    Sound deathSound() {
        return Sound.ORB_PICKUP;
    }

    /** No fall damage: a fall off the islands is the void, a jump down never hurts. */
    @Override
    boolean fallDamage() {
        return false;
    }

    /** The two blocks where the player comes back (feet and head) go first: nobody is walled in. */
    @Override
    void respawn(Player player, Gamer gamer) {
        Block feet = spawnOf(gamer).getBlock();
        for (Block block : new Block[] {feet, feet.getRelative(BlockFace.UP)}) {
            if (block.getType() != Material.AIR && block.getType() != Material.BED_BLOCK) {
                block.setType(Material.AIR);
            }
        }
        super.respawn(player, gamer);
    }

    /** The wait before a new life: the server's, {@value #RESPAWN_SECONDS} seconds at most. */
    static int respawnOf(int server) {
        return Math.min(server, RESPAWN_SECONDS);
    }

    /** No forge, no shop, no diamond nor emerald. */
    @Override
    boolean economy() {
        return false;
    }

    @Override
    boolean upgrades() {
        return false;
    }

    /** The defense the map has on each bed is the team's own: breakable, as if built by the players. */
    @Override
    void setUp() {
        for (Team team : teams) {
            if (team.points != null && team.points.bed != null) {
                Defense.free(instance, team.points.bed.blockIn(instance.world()));
            }
        }
    }

    /**
     * Leather armour of the team's colour and the mode's kit, at each life; the pickaxe and the axe
     * with Efficiency I. The player alone of a 1v2: the leggings, boots and sword of stuff-ameliore.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        BedwarsSettings.Stuff stuff = gamer.team == strong ? settings.strongStuff() : null;
        gamer.armor = stuff == null ? 0 : stuff.armour;
        wearArmor(player, gamer);
        ItemStack[] kit = lobbyKit(player, gamer);
        if (kit != null) {
            inventory.setContents(kit);
        } else {
            for (ItemStack item : defaultKit()) {
                inventory.addItem(kitItem(item, gamer));
            }
        }
        ItemStack[] contents = inventory.getContents();
        if (stuff != null) {
            for (int slot : swordsAs(contents, stuff.sword)) {
                contents[slot] = kitItem(contents[slot], gamer);
            }
        }
        efficient(contents);
        inventory.setContents(arranged(kitOfLife(contents, gamer), layouts.get(gamer.id)));
        player.updateInventory();
    }

    /**
     * The kit of a life, before each item goes where the player had put it: as it is, unless a mode
     * adds to it (RBW Roles: the items of the player's role).
     */
    ItemStack[] kitOfLife(ItemStack[] contents, Gamer gamer) {
        return contents;
    }

    /** The Protection of stuff-ameliore on the armour of the player alone of a 1v2; none on the others (no upgrade). */
    @Override
    int armourProtection(Gamer gamer) {
        return gamer.team == strong ? settings.strongStuff().protection : super.armourProtection(gamer);
    }

    /**
     * Each sword of these items becomes this one, in its slot (the better sword of the player alone
     * of a 1v2): the slots changed, whose items are new, not yet made unbreakable.
     */
    static List<Integer> swordsAs(ItemStack[] items, Material sword) {
        List<Integer> changed = new ArrayList<>();
        for (int slot = 0; slot < items.length; slot++) {
            ItemStack item = items[slot];
            if (item != null && item.getType().name().endsWith("_SWORD") && item.getType() != sword) {
                items[slot] = new ItemStack(sword, item.getAmount());
                changed.add(slot);
            }
        }
        return changed;
    }

    /** Every death (a hit, the void, a fall...): where the player had put the items, kept for the next life. */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        layouts.put(gamer.id, layoutOf(victim.getInventory().getContents(), layouts.get(gamer.id)));
    }

    /**
     * The item of each slot of an inventory (null: empty). A kind of item the player no longer has
     * (all the wool placed) keeps the slot it had in the last layout, when that slot is free now.
     */
    static Material[] layoutOf(ItemStack[] contents, Material[] before) {
        Material[] layout = new Material[contents.length];
        Set<Material> present = EnumSet.noneOf(Material.class);
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && item.getType() != Material.AIR) {
                layout[slot] = item.getType();
                present.add(item.getType());
            }
        }
        if (before != null) {
            for (int slot = 0; slot < Math.min(layout.length, before.length); slot++) {
                if (layout[slot] == null && before[slot] != null && !present.contains(before[slot])) {
                    layout[slot] = before[slot];
                }
            }
        }
        return layout;
    }

    /**
     * The kit in the places of a layout: each item where the layout has its kind (two stacks of
     * wool in its two slots of wool, in order), the others where the kit has them, else in the first
     * free slot. The kit itself without a layout (the first life: the lobby's arrangement).
     */
    static ItemStack[] arranged(ItemStack[] kit, Material[] layout) {
        if (layout == null) {
            return kit;
        }
        ItemStack[] out = new ItemStack[Math.max(kit.length, layout.length)];
        boolean[] placed = new boolean[kit.length];
        for (int slot = 0; slot < layout.length; slot++) {
            if (layout[slot] == null) {
                continue;
            }
            for (int i = 0; i < kit.length; i++) {
                if (!placed[i] && kit[i] != null && kit[i].getType() == layout[slot]) {
                    out[slot] = kit[i];
                    placed[i] = true;
                    break;
                }
            }
        }
        for (int i = 0; i < kit.length; i++) {
            if (placed[i] || kit[i] == null || kit[i].getType() == Material.AIR) {
                continue;
            }
            int slot = out[i] == null ? i : firstFree(out);
            if (slot >= 0) {
                out[slot] = kit[i];
            }
        }
        return out;
    }

    private static int firstFree(ItemStack[] items) {
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null) {
                return slot;
            }
        }
        return -1;
    }

    /** Efficiency I on every pickaxe and axe of these items (the rest as they are). */
    static void efficient(ItemStack[] items) {
        for (ItemStack item : items) {
            if (item != null && digs(item.getType()) && item.getEnchantmentLevel(Enchantment.DIG_SPEED) < 1) {
                item.addUnsafeEnchantment(Enchantment.DIG_SPEED, 1);
            }
        }
    }

    /** True for a pickaxe or an axe. */
    static boolean digs(Material type) {
        String name = type.name();
        return name.endsWith("_PICKAXE") || name.endsWith("_AXE");
    }

    /** The items of {@link #KIT}, not yet in the team's colour. */
    static ItemStack[] defaultKit() {
        return items(KIT);
    }

    /** The items of a kit written as materials, each with its amount ("WOOL 64"). */
    static ItemStack[] items(String[] kit) {
        ItemStack[] items = new ItemStack[kit.length];
        for (int i = 0; i < kit.length; i++) {
            String[] parts = kit[i].split(" ");
            items[i] = new ItemStack(Material.valueOf(parts[0]), parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
        }
        return items;
    }

    /** No generator to upgrade: the end of the beds, then the end of the game (of the round, in turn). */
    @Override
    void events() {
        if (turns != null && (over || roundOver)) {
            return;
        }
        if (seconds == BEDS_GONE_SECONDS) {
            for (Team team : teams) {
                if (team.bed) {
                    destroyBed(team);
                }
            }
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "All beds have been destroyed!", Sound.ENDERDRAGON_GROWL);
            title(ChatColor.RED + "" + ChatColor.BOLD + "BEDS DESTROYED", ChatColor.WHITE + "Nobody respawns any more!");
        } else if (seconds >= GAME_END_SECONDS) {
            if (turns != null) {
                broadcast(ChatColor.YELLOW + "Time is up: nobody wins the round.", Sound.NOTE_BASS);
                roundOver(null);
                return;
            }
            broadcast(ChatColor.YELLOW + "Time is up: the game ends in a draw.", Sound.NOTE_BASS);
            end(null);
        }
    }

    // --- The 1v2 in turn ------------------------------------------------------------------------

    /**
     * In turn: a player gone ends the game at once (a 1v2 needs the three), on the points; the
     * last team standing wins the round, not the game. Else the game's own end.
     */
    @Override
    void checkEnd() {
        if (turns == null) {
            super.checkEnd();
            return;
        }
        if (phase == Phase.ENDED || over) {
            return;
        }
        if (present().size() < gamers.size()) {
            over = true;
            broadcast(ChatColor.GRAY + "A player left: the game ends on the points.", null);
            turns.finish();
            return;
        }
        if (phase != Phase.PLAYING || roundOver) {
            return;
        }
        List<Team> alive = new ArrayList<>();
        for (Team team : teams) {
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive.add(team);
                    break;
                }
            }
        }
        if (alive.size() <= 1) {
            roundOver(alive.isEmpty() ? null : alive.get(0));
        }
    }

    /** The round is over: its points, then the next round a moment later, or the end of the game. */
    private void roundOver(Team winner) {
        roundOver = true;
        // nobody fights or builds any more, but everyone moves as they like
        phase = Phase.WAITING;
        boolean last = turns.roundWon(winner);
        sidebars();
        if (last) {
            over = true;
            later(BETWEEN_ROUNDS_TICKS, turns::finish);
            return;
        }
        later(BETWEEN_ROUNDS_TICKS, this::nextRound);
    }

    /**
     * The map as it was (no block placed, the beds and their defense back, nothing on the ground),
     * the next player alone in the first team, everyone on their spawn with their kit, a countdown,
     * and the round, its clock from 0 (the beds go again at {@value #BEDS_GONE_SECONDS} seconds).
     */
    private void nextRound() {
        if (phase == Phase.ENDED || over) {
            return;
        }
        seconds = 0;
        instance.rollback();
        utilities.clear();
        removeUnusedBeds();
        for (Team team : teams) {
            team.bed = true;
        }
        setUp();
        teamsBackIn();
        turns.assignTeams();
        roundOver = false;
        phase = Phase.STARTING;
        String alone = turns.nameOf(turns.rotation.alone());
        for (Gamer gamer : gamers.values()) {
            cancel(gamer.respawn);
            gamer.respawn = null;
            gamer.respawning = false;
            gamer.eliminated = false;
            gamer.lastDamager = null;
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            place(player, gamer);
            if (teamNameTags()) {
                plugin.lobby().setGameNameTag(player, gamer.team.color.letter() + " " + gamer.team.color.chat());
            }
            player.sendTitle(ChatColor.YELLOW + "" + ChatColor.BOLD + "ROUND " + turns.rotation.round(), gamer.team == strong
                    ? ChatColor.GOLD + "You play alone, with the better stuff" : ChatColor.WHITE + alone + ChatColor.GRAY
                    + " plays alone: you are together");
        }
        sidebars();
        cancel(roundCountdown);
        final int[] left = {ROUND_COUNTDOWN};
        roundCountdown = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED) {
                cancel(roundCountdown);
                return;
            }
            if (left[0] > 0) {
                broadcast(ChatColor.YELLOW + "Round " + turns.rotation.round() + " starts in " + ChatColor.RED + left[0]
                        + ChatColor.YELLOW + "...", Sound.NOTE_STICKS);
                title(ChatColor.RED + "" + ChatColor.BOLD + left[0], mapLine());
                left[0]--;
                return;
            }
            cancel(roundCountdown);
            roundCountdown = null;
            phase = Phase.PLAYING;
            title(ChatColor.GREEN + "" + ChatColor.BOLD + "FIGHT!", "");
            sidebars();
        });
    }

    /** The sidebar of a game, with the bed fight's own clock on top. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = super.lines(viewer);
        if (phase != Phase.STARTING && !lines.isEmpty()) {
            lines.set(0, nextEvent(seconds));
        }
        if (turns != null) {
            // the clock and the teams, then the rounds and the points, in place of the kills
            List<String> rounds = new ArrayList<>(lines.subList(0, Math.min(lines.size(), 2 + teams.size())));
            rounds.add(" ");
            rounds.addAll(turns.lines(viewer));
            return rounds;
        }
        return lines;
    }

    /** "Bed Gone in 9:58", then "Game End in 4:12". */
    static String nextEvent(int seconds) {
        if (seconds < BEDS_GONE_SECONDS) {
            return ChatColor.WHITE + "Bed Gone in " + ChatColor.GREEN + clock(BEDS_GONE_SECONDS - seconds);
        }
        if (seconds < GAME_END_SECONDS) {
            return ChatColor.WHITE + "Game End in " + ChatColor.GREEN + clock(GAME_END_SECONDS - seconds);
        }
        return ChatColor.WHITE + "Game End";
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team. Break the other bed through its defense and protect yours: you come back"
                + " while it stands.");
        player.sendMessage(ChatColor.GRAY + "No shop, no forge: your kit at each life (edit it in the lobby). The beds go at "
                + clock(BEDS_GONE_SECONDS) + ", a draw at " + clock(GAME_END_SECONDS) + ". /spawn takes you back to the lobby.");
        if (strong != null) {
            String stuff = stuffOf(settings.strongStuff());
            player.sendMessage(ChatColor.GOLD + (gamer.team == strong
                    ? "You play alone against two, with a better stuff at each life: " + stuff + "."
                    : "The player alone has a better stuff at each life: " + stuff + "."));
        }
        if (turns != null) {
            player.sendMessage(ChatColor.YELLOW + turns.rule());
        }
    }

    private static final String[] TIERS = {"leather", "chainmail", "iron", "diamond"};
    private static final String[] PROTECTION = {"", "I", "II", "III", "IV"};

    /** The better stuff, as the players read it: "iron leggings and boots, a stone sword, Protection I". */
    static String stuffOf(BedwarsSettings.Stuff stuff) {
        List<String> parts = new ArrayList<>();
        if (stuff.armour > 0) {
            parts.add(TIERS[stuff.armour] + " leggings and boots");
        }
        String sword = stuff.sword.name().substring(0, stuff.sword.name().length() - "_SWORD".length());
        String word = sword.equals("WOOD") ? "wooden" : sword.equals("GOLD") ? "golden" : sword.toLowerCase(Locale.ROOT);
        parts.add((word.startsWith("i") ? "an " : "a ") + word + " sword");
        if (stuff.protection > 0) {
            parts.add("Protection " + PROTECTION[stuff.protection]);
        }
        return String.join(", ", parts);
    }
}
