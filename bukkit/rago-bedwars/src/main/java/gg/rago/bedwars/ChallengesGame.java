package gg.rago.bedwars;

import gg.rago.lobby.api.Challenge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Bed Wars Challenges (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), 1v1 or 2v2:
 * a game of Ranked Bedwars (its maps, forges, shops and banned items, no ELO) where each player may
 * take on a challenge ({@link Challenge}) in a menu during the countdown (challenges.secondes-choix
 * seconds, down to {@value #READY_COUNTDOWN} once everyone has chosen). The game holds them to it
 * ({@link ChallengeRules}): the shop does not sell what it forbids, they can neither pick it up nor
 * keep it (a teammate's gift, a chest: dropped at their feet), nor place a block it forbids, nor buy
 * the upgrades it forbids; no armour at all, one life, the clock of the speedrun. Won with it kept,
 * still standing, against teams beaten in play (each its bed broken or its players out by a death:
 * not a game the others left before), it is done for good: the lobby gives its title. No challenge:
 * a normal game. Main thread only.
 */
final class ChallengesGame extends BedwarsGame {

    /** The countdown once every player has chosen. */
    static final int READY_COUNTDOWN = 3;
    /** After the start of the game, when the menus open (the players are on the map). */
    static final long MENU_DELAY_TICKS = 10L;
    /** The least time between two warnings of a player's challenge. */
    static final long WARN_MS = 3_000L;

    /** The challenge of each player who took one. */
    final Map<UUID, Challenge> chosen = new HashMap<>();
    /** Who chose to play without one. */
    private final Set<UUID> without = new HashSet<>();
    /** Set at the start: nobody changes challenge any more. */
    private boolean locked;
    private final ChallengeRules challengeRules;
    /** When each player was last warned by their challenge. */
    private final Map<UUID, Long> warned = new HashMap<>();
    /** At the end: whether each player's challenge was kept, in the order of the players. */
    private final Map<UUID, Boolean> kept = new LinkedHashMap<>();
    /** The players out of the game by a final death (not by leaving it). */
    private final Set<UUID> fallen = new HashSet<>();

    ChallengesGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.challengeRules = new ChallengeRules(catalog);
    }

    // --- The choice of the challenges ---------------------------------------------------------------

    /** The countdown is the time to choose. */
    @Override
    int countdownSeconds() {
        return settings.challengesChoiceSeconds();
    }

    @Override
    void begin() {
        super.begin();
        later(MENU_DELAY_TICKS, this::offerChallenges);
    }

    /** True while the challenges may be chosen: the countdown before the game. */
    boolean choosing() {
        return phase == Phase.STARTING && !locked;
    }

    private void offerChallenges() {
        if (!choosing()) {
            return;
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer)) {
                openChallenges(player, gamer);
            }
        }
    }

    private void openChallenges(Player player, Gamer gamer) {
        Set<Challenge> done = plugin.lobby().challengesDone(gamer.id);
        Challenge mine = chosen.get(gamer.id);
        List<ItemStack> options = new ArrayList<>();
        for (Challenge challenge : Challenge.values()) {
            List<String> lore = new ArrayList<>();
            for (String line : challenge.description) {
                lore.add(ChatColor.GRAY + line);
            }
            lore.add("");
            lore.add(ChatColor.WHITE + "Title: " + ChatColor.GOLD + challenge.title);
            if (done.contains(challenge)) {
                lore.add(ChatColor.GREEN + "Done before: its title is yours");
            }
            lore.add("");
            lore.add(mine == challenge ? ChatColor.GREEN + "Your challenge" : ChatColor.YELLOW + "Click to take it");
            options.add(ChoiceMenu.option(challenge.icon, (short) 0, (mine == challenge ? ChatColor.GREEN : ChatColor.GOLD)
                    + challenge.displayName, lore));
        }
        boolean none = without.contains(gamer.id);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "A normal game: no handicap,");
        lore.add(ChatColor.GRAY + "no title.");
        lore.add("");
        lore.add(none ? ChatColor.GREEN + "Your choice" : ChatColor.YELLOW + "Click to choose it");
        options.add(ChoiceMenu.option(Material.BARRIER, (short) 0, (none ? ChatColor.GREEN : ChatColor.GRAY) + "No challenge", lore));
        ChoiceMenu.open(player, "Your challenge", options,
                (who, index) -> choose(who, index < Challenge.values().length ? Challenge.values()[index] : null));
    }

    /** The player takes this challenge (null: none): their armour at once; once everyone has chosen, the countdown short. */
    private void choose(Player player, Challenge challenge) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !choosing()) {
            player.closeInventory();
            return;
        }
        if (challenge == null) {
            chosen.remove(gamer.id);
            without.add(gamer.id);
        } else {
            chosen.put(gamer.id, challenge);
            without.remove(gamer.id);
        }
        wearArmor(player, gamer);
        player.closeInventory();
        player.playSound(player.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
        player.sendMessage(challenge == null ? ChatColor.YELLOW + "No challenge: a normal game."
                : ChatColor.GOLD + "Your challenge: " + challenge.displayName + ChatColor.GRAY + " - "
                        + String.join(" ", challenge.description) + " Win with it for the title " + ChatColor.GOLD + challenge.title
                        + ChatColor.GRAY + ".");
        sidebars();
        if (everyoneChose()) {
            shortenCountdown(READY_COUNTDOWN);
        }
    }

    private boolean everyoneChose() {
        for (Gamer gamer : present()) {
            if (!chosen.containsKey(gamer.id) && !without.contains(gamer.id)) {
                return false;
            }
        }
        return true;
    }

    /** A right click while the challenges are chosen: the menu again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !choosing()) {
            return super.use(player, item);
        }
        openChallenges(player, gamer);
        return true;
    }

    /** The game is on: the menus close, each player is told their challenge, everyone those of the game. */
    @Override
    void started() {
        super.started();
        locked = true;
        List<String> roster = new ArrayList<>();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                chosen.remove(gamer.id);
                continue;
            }
            if (ChoiceMenu.isOpen(player)) {
                player.closeInventory();
            }
            Challenge challenge = chosen.get(gamer.id);
            if (challenge == null) {
                player.sendMessage(ChatColor.GRAY + "No challenge: a normal game, no title.");
                continue;
            }
            roster.add(gamer.coloured() + ChatColor.GRAY + " " + challenge.displayName);
            wearArmor(player, gamer);
            player.sendMessage(ChatColor.GOLD + "Challenge " + challenge.displayName + ": " + ChatColor.YELLOW
                    + String.join(" ", challenge.description) + ChatColor.GRAY + " Keep it and win, still standing, for the title "
                    + ChatColor.GOLD + challenge.title + ChatColor.GRAY + ".");
        }
        if (!roster.isEmpty()) {
            broadcast(ChatColor.GOLD + "Challenges: " + String.join(ChatColor.GRAY + ", ", roster), null);
        }
        sidebars();
    }

    /** The challenge of this player, or null. */
    Challenge challengeOf(Gamer gamer) {
        return gamer == null ? null : chosen.get(gamer.id);
    }

    // --- The rules of the challenges ----------------------------------------------------------------

    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        String refused = super.cannotBuy(gamer, item);
        return refused != null ? refused : challengeRules.shopRefusal(challengeOf(gamer), item);
    }

    @Override
    boolean buyUpgrade(Player player, Upgrades.Kind kind) {
        return !refusesUpgrade(player) && super.buyUpgrade(player, kind);
    }

    @Override
    boolean buyTrap(Player player, Upgrades.Trap trap) {
        return !refusesUpgrade(player) && super.buyTrap(player, trap);
    }

    private boolean refusesUpgrade(Player player) {
        Challenge challenge = chosen.get(player.getUniqueId());
        if (!ChallengeRules.refusesUpgrades(challenge)) {
            return false;
        }
        player.sendMessage(ChatColor.RED + ChallengeRules.refusal(challenge));
        player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
        return true;
    }

    /** No armour at all for the challenge No Armour, the team's upgrade neither. */
    @Override
    void wearArmor(Player player, Gamer gamer) {
        if (challengeOf(gamer) == Challenge.NO_ARMOUR) {
            player.getInventory().setArmorContents(null);
            return;
        }
        super.wearArmor(player, gamer);
    }

    /** One Life: the first death is the last, bed or no bed. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return challengeOf(gamer) == Challenge.ONE_LIFE || super.finalDeath(gamer);
    }

    @Override
    String refusedPlace(Player player, Block block) {
        Gamer gamer = gamers.get(player.getUniqueId());
        Challenge challenge = challengeOf(gamer);
        if (challenge == Challenge.WOOL_ONLY && challengeRules.blocks().contains(block.getType())
                || challenge == Challenge.OPEN_BED && gamer.team.bed
                        && ChallengeRules.nearBed(gamer.team.bedPoint(), block.getX(), block.getY(), block.getZ())) {
            return ChallengeRules.refusal(challenge);
        }
        return null;
    }

    @Override
    boolean refusesPickup(Player player, Item item) {
        Challenge challenge = chosen.get(player.getUniqueId());
        if (!challengeRules.forbids(challenge, item.getItemStack().getType())) {
            return false;
        }
        warn(player, challenge);
        return true;
    }

    private void warn(Player player, Challenge challenge) {
        long now = System.currentTimeMillis();
        Long last = warned.get(player.getUniqueId());
        if (last != null && now - last < WARN_MS) {
            return;
        }
        warned.put(player.getUniqueId(), now);
        player.sendMessage(ChatColor.RED + ChallengeRules.refusal(challenge));
    }

    /** Each second: what each challenge forbids leaves the hands of its player; the speedrun told when it is too late. */
    @Override
    void everySecond() {
        super.everySecond();
        for (Gamer gamer : gamers.values()) {
            Challenge challenge = chosen.get(gamer.id);
            Player player = Bukkit.getPlayer(gamer.id);
            if (challenge == null || player == null || gamer.eliminated || gamer.respawning || !present(gamer)) {
                continue;
            }
            keepTo(player, challenge);
            if (challenge == Challenge.SPEEDRUN && seconds == Challenge.SPEEDRUN_SECONDS + 1) {
                player.sendMessage(ChatColor.RED + "Speedrun lost: more than " + clock(Challenge.SPEEDRUN_SECONDS)
                        + " played. Play on for the win.");
                player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.8f);
            }
        }
    }

    /** What the challenge forbids, got from a teammate or a chest, dropped at the player's feet. */
    private void keepTo(Player player, Challenge challenge) {
        PlayerInventory inventory = player.getInventory();
        if (challenge == Challenge.NO_ARMOUR) {
            for (ItemStack piece : inventory.getArmorContents()) {
                if (piece != null && piece.getType() != Material.AIR) {
                    inventory.setArmorContents(null);
                    break;
                }
            }
        }
        boolean dropped = false;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && challengeRules.forbids(challenge, item.getType())) {
                inventory.setItem(slot, null);
                player.getWorld().dropItemNaturally(player.getLocation(), item);
                dropped = true;
            }
        }
        if (dropped) {
            warn(player, challenge);
        }
    }

    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        if (finalKill) {
            fallen.add(victim.id);
        }
    }

    // --- The end ------------------------------------------------------------------------------------

    /** True if this team was beaten in play: its bed broken, or each of its players out by a death (One Life). */
    private boolean beatenInPlay(Team team) {
        if (!team.bed) {
            return true;
        }
        for (UUID member : team.members) {
            if (!fallen.contains(member)) {
                return false;
            }
        }
        return true;
    }

    /** Each challenge kept or lost, then the game's end; the lobby gives the titles of those kept. */
    @Override
    void end(Team winner) {
        boolean beaten = winner != null;
        for (Team team : teams) {
            if (team != winner && !beatenInPlay(team)) {
                beaten = false;
            }
        }
        kept.clear();
        for (Gamer gamer : gamers.values()) {
            Challenge challenge = chosen.get(gamer.id);
            if (challenge != null) {
                kept.put(gamer.id, ChallengeRules.kept(challenge, winner != null && gamer.team == winner, !gamer.eliminated,
                        present(gamer), beaten, seconds));
            }
        }
        super.end(winner);
        if (!recordsResult()) {
            return;
        }
        for (Map.Entry<UUID, Boolean> entry : kept.entrySet()) {
            if (entry.getValue()) {
                plugin.lobby().challengeCompleted(modeId, entry.getKey(), chosen.get(entry.getKey()));
            }
        }
    }

    // --- What the players read ----------------------------------------------------------------------

    /**
     * The clock, the player's challenge under it (the time left of the speedrun), then the teams and
     * the kills: 9 lines in 1v1 and 2v2, the room of a game's sidebar (SIDEBAR_ROOM).
     */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = super.lines(viewer);
        lines.add(Math.min(1, lines.size()), challengeLine(viewer));
        return lines;
    }

    private String challengeLine(Gamer viewer) {
        Challenge challenge = challengeOf(viewer);
        if (challenge == null) {
            return ChatColor.WHITE + "Challenge: " + ChatColor.GRAY + (choosing() ? "choose one" : "none");
        }
        if (challenge == Challenge.SPEEDRUN && phase == Phase.PLAYING) {
            int left = Challenge.SPEEDRUN_SECONDS - seconds;
            return ChatColor.WHITE + "Speedrun: " + (left >= 0 ? ChatColor.GREEN + clock(left) + " left" : ChatColor.RED + "too late");
        }
        return ChatColor.WHITE + "Challenge: " + ChatColor.GOLD + challenge.displayName;
    }

    /** The first killers, then each challenge of the game, kept or lost. */
    @Override
    List<String> endBoard() {
        List<String> lines = super.endBoard();
        List<String> report = new ArrayList<>();
        for (Map.Entry<UUID, Boolean> entry : kept.entrySet()) {
            Gamer gamer = gamers.get(entry.getKey());
            Challenge challenge = chosen.get(entry.getKey());
            if (gamer != null && challenge != null) {
                report.add("  " + ChatColor.GOLD + challenge.displayName + ChatColor.GRAY + " - " + gamer.coloured() + ChatColor.GRAY
                        + " - " + (entry.getValue() ? ChatColor.GREEN + "kept" : ChatColor.RED + "lost"));
            }
        }
        if (!report.isEmpty() && !lines.isEmpty()) {
            lines.add("");
        }
        lines.addAll(report);
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        super.welcome(player, gamer);
        player.sendMessage(ChatColor.GOLD + "Bed Wars Challenges: " + ChatColor.YELLOW + "choose a challenge in the menu, keep it"
                + " and win, still standing: its title is yours for good (/challenges). No challenge: a normal game.");
        player.sendMessage(ChatColor.GRAY + "Closed the menu? Right click to open it again. The rules of Ranked Bedwars, no ELO;"
                + " a win counts for the challenge against players beaten in play (bed broken or out), not when they leave.");
    }
}
