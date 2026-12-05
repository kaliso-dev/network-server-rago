package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * RBW Roles (the analysis of 5/12, Abel: « Code tout ce que tu m'as dis »), 2v2 or 4v4: Bed Fight
 * where each player of a team has a different role of a team of Ranked Bed Wars ({@link RbwRole}:
 * bridger, rusher, defender, support), to learn to play as a team. The roles are chosen in a menu
 * during the countdown (rbw-roles.secondes-choix seconds, down to {@value #READY_COUNTDOWN} once
 * everyone has one); at the start, who chose none gets the first free one (a rusher, then a
 * defender...). Each role has its items on top of the kit of Bed Fight at each life, and its number:
 * the beds broken of the rusher, the blocks placed of the bridger, the enemies the defender kills
 * near their bed (within {@value #STOP_RADIUS} blocks), the assists of the support (a hit on an
 * enemy a teammate kills within {@value #ASSIST_MS} ms); the sidebar shows it, the end of the game
 * those of everyone. The defender's alarm: an enemy within {@value #ALARM_RADIUS} blocks of their
 * bed, and the defender has a title, their team a line in the chat ({@value #ALARM_COOLDOWN_MS} ms
 * at least between two). The rest is Bed Fight. Main thread only.
 */
final class RolesBedFightGame extends BedFightGame {

    /** The countdown once every player has a role. */
    static final int READY_COUNTDOWN = 3;
    /** After the start of the game, when the menus of the roles open (the players are in the map). */
    static final long MENU_DELAY_TICKS = 10L;
    /** How near the bed of the defender's team an enemy sets off the alarm, in blocks. */
    static final double ALARM_RADIUS = 8.0;
    /** The least time between two alarms of a team. */
    static final long ALARM_COOLDOWN_MS = 10_000L;
    /** How near their bed (across, the height not counted) a kill counts as stopped by the defender. */
    static final double STOP_RADIUS = 10.0;
    /** How long before a kill a hit on the victim is an assist. */
    static final long ASSIST_MS = 10_000L;

    /** The role of each player (once chosen, or given at the start). */
    final Map<UUID, RbwRole> roles = new HashMap<>();
    /** Set at the start: nobody changes role any more. */
    private boolean locked;
    private final Map<UUID, Integer> blocks = new HashMap<>();
    private final Map<UUID, Integer> stops = new HashMap<>();
    private final Map<UUID, Integer> assists = new HashMap<>();
    /** For each player, who hit them and when: for the assists. */
    private final Map<UUID, Map<UUID, Long>> hitsOn = new HashMap<>();
    /** Where each player died, from the death to the count of it. */
    private final Map<UUID, Location> deathSpots = new HashMap<>();
    /** The teams whose alarm rings (an enemy at the bed now), and when each rang last. */
    private final Set<Team> alarmOn = new HashSet<>();
    private final Map<Team, Long> lastAlarm = new HashMap<>();

    RolesBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
    }

    // --- The choice of the roles --------------------------------------------------------------------

    /** The countdown is the time to choose the roles. */
    @Override
    int countdownSeconds() {
        return settings.rolesChoiceSeconds();
    }

    @Override
    void begin() {
        super.begin();
        later(MENU_DELAY_TICKS, this::offerRoles);
    }

    /** True while the roles may be chosen: the countdown before the game. */
    boolean choosing() {
        return phase == Phase.STARTING && !locked;
    }

    /** The menu of the roles to each player who has none yet. */
    private void offerRoles() {
        if (!choosing()) {
            return;
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer) && !roles.containsKey(gamer.id)) {
                openRoles(player, gamer);
            }
        }
    }

    /** The player of this team, still in the game, who has this role; null if it is free. */
    Gamer holderOf(Team team, RbwRole role) {
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            if (roles.get(member) == role && gamer != null && present(gamer)) {
                return gamer;
            }
        }
        return null;
    }

    private void openRoles(Player player, Gamer gamer) {
        List<ItemStack> options = new ArrayList<>();
        for (RbwRole role : RbwRole.values()) {
            Gamer holder = holderOf(gamer.team, role);
            List<String> lore = new ArrayList<>();
            for (String line : role.lore) {
                lore.add(ChatColor.GRAY + line);
            }
            lore.add("");
            lore.add(holder == null ? ChatColor.YELLOW + "Click to take it" : holder == gamer ? ChatColor.GREEN + "Your role"
                    : ChatColor.RED + "Taken by " + holder.name);
            options.add(ChoiceMenu.option(role.icon, (short) 0, (holder == null || holder == gamer ? ChatColor.GOLD
                    : ChatColor.GRAY) + role.title, lore));
        }
        ChoiceMenu.open(player, "Your role", options, (who, index) -> choose(who, RbwRole.values()[index]));
    }

    /**
     * The player takes this role, if no teammate has it: their kit with its items at once, their
     * team told, the menus of the teammates made again; once everyone has one, the countdown short.
     */
    private void choose(Player player, RbwRole role) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !choosing()) {
            player.closeInventory();
            return;
        }
        Gamer holder = holderOf(gamer.team, role);
        if (holder == gamer) {
            player.closeInventory();
            return;
        }
        if (holder != null) {
            player.sendMessage(ChatColor.RED + holder.name + " is the " + role.title + " already: choose another role.");
            player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 1f);
            return;
        }
        roles.put(gamer.id, role);
        giveKit(player, gamer);
        player.closeInventory();
        player.playSound(player.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
        tellTeam(gamer.team, gamer.coloured() + ChatColor.YELLOW + " is the " + ChatColor.GOLD + role.title + ChatColor.YELLOW
                + ": " + role.job + ".");
        for (UUID member : gamer.team.members) {
            Gamer mate = gamers.get(member);
            Player other = Bukkit.getPlayer(member);
            if (mate != null && mate != gamer && other != null && present(mate) && ChoiceMenu.isOpen(other)) {
                openRoles(other, mate);
            }
        }
        sidebars();
        if (everyoneHasARole()) {
            shortenCountdown(READY_COUNTDOWN);
        }
    }

    /** True if every player in the game has a role, or none is free in their team. */
    private boolean everyoneHasARole() {
        for (Gamer gamer : present()) {
            if (roles.containsKey(gamer.id)) {
                continue;
            }
            for (RbwRole role : RbwRole.values()) {
                if (holderOf(gamer.team, role) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A right click while the roles are chosen: the menu again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || !choosing()) {
            return super.use(player, item);
        }
        openRoles(player, gamer);
        return true;
    }

    /**
     * The game is on: who chose no role gets the first free one of their team (their kit again), the
     * menus close, each player is told their role and their team's.
     */
    @Override
    void started() {
        super.started();
        locked = true;
        for (Team team : teams) {
            List<UUID> here = new ArrayList<>();
            Map<UUID, RbwRole> chosen = new HashMap<>();
            for (UUID member : team.members) {
                Gamer gamer = gamers.get(member);
                if (gamer == null || !present(gamer)) {
                    roles.remove(member);
                    continue;
                }
                here.add(member);
                if (roles.containsKey(member)) {
                    chosen.put(member, roles.get(member));
                }
            }
            Map<UUID, RbwRole> all = RbwRole.fill(here, chosen);
            List<String> roster = new ArrayList<>();
            for (UUID member : here) {
                Gamer gamer = gamers.get(member);
                Player player = Bukkit.getPlayer(member);
                RbwRole role = all.get(member);
                if (player != null && ChoiceMenu.isOpen(player)) {
                    player.closeInventory();
                }
                if (role == null) {
                    // a fifth player of a team: the kit of Bed Fight alone
                    roles.remove(member);
                    continue;
                }
                boolean given = roles.get(member) != role;
                roles.put(member, role);
                roster.add(gamer.coloured() + ChatColor.GRAY + " " + role.title);
                if (player == null) {
                    continue;
                }
                if (given) {
                    giveKit(player, gamer);
                }
                player.sendMessage(ChatColor.GOLD + "You are the " + role.title + ": " + ChatColor.YELLOW + role.job + "."
                        + (given ? ChatColor.GRAY + " (given: you chose none)" : ""));
                if (role == RbwRole.RUSHER) {
                    rush(player);
                }
            }
            if (!roster.isEmpty()) {
                tellTeam(team, ChatColor.GRAY + "Your team: " + String.join(ChatColor.GRAY + ", ", roster));
            }
        }
        sidebars();
    }

    private void tellTeam(Team team, String message) {
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (player != null && gamer != null && present(gamer)) {
                player.sendMessage(message);
            }
        }
    }

    // --- The roles in the game --------------------------------------------------------------------------

    /** The kit of Bed Fight with the items of the player's role, and the rusher's Efficiency. */
    @Override
    ItemStack[] kitOfLife(ItemStack[] contents, Gamer gamer) {
        RbwRole role = roles.get(gamer.id);
        if (role == null) {
            return contents;
        }
        List<ItemStack> extras = new ArrayList<>();
        for (ItemStack item : role.extras()) {
            extras.add(kitItem(item, gamer));
        }
        ItemStack[] out = RbwRole.withExtras(contents, extras);
        for (ItemStack item : out) {
            if (item == null) {
                continue;
            }
            int level = RbwRole.efficiency(role, item.getType());
            if (level > item.getEnchantmentLevel(Enchantment.DIG_SPEED)) {
                item.addUnsafeEnchantment(Enchantment.DIG_SPEED, level);
            }
        }
        return out;
    }

    /** The rusher's Speed I, for {@value RbwRole#RUSH_SPEED_SECONDS} seconds. */
    private static void rush(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, RbwRole.RUSH_SPEED_SECONDS * 20, 0), true);
    }

    @Override
    void respawn(Player player, Gamer gamer) {
        super.respawn(player, gamer);
        if (roles.get(gamer.id) == RbwRole.RUSHER) {
            rush(player);
        }
    }

    /** Each block placed during the game counts for the bridger's number (everyone's, shown for the bridger). */
    @Override
    void placed(Player player, Block block) {
        super.placed(player, block);
        if (phase == Phase.PLAYING) {
            blocks.merge(player.getUniqueId(), 1, Integer::sum);
        }
    }

    @Override
    void hit(Gamer victim, Gamer attacker) {
        super.hit(victim, attacker);
        hitsOn.computeIfAbsent(victim.id, id -> new HashMap<>()).put(attacker.id, System.currentTimeMillis());
    }

    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        super.beforeDeath(victim, gamer);
        deathSpots.put(gamer.id, victim.getLocation().clone());
    }

    /**
     * A kill: an assist to each teammate of the killer who hit the victim in the last {@value #ASSIST_MS}
     * ms; a stop to the killer if they are the defender and the victim died near their standing bed.
     */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        Location spot = deathSpots.remove(victim.id);
        Map<UUID, Long> hits = hitsOn.remove(victim.id);
        if (author == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (hits != null) {
            for (Map.Entry<UUID, Long> hit : hits.entrySet()) {
                Gamer helper = gamers.get(hit.getKey());
                if (helper != null && helper != author && helper.team == author.team && assisted(hit.getValue(), now)) {
                    assists.merge(helper.id, 1, Integer::sum);
                }
            }
        }
        MapPoint bed = author.team.bedPoint();
        if (roles.get(author.id) == RbwRole.DEFENDER && spot != null && author.team.bed && bed != null
                && RbwRole.within(spot.getX() - (bed.x() + 0.5), 0, spot.getZ() - (bed.z() + 0.5), STOP_RADIUS)) {
            stops.merge(author.id, 1, Integer::sum);
        }
    }

    /** True if a hit at this time is an assist for a kill at that time. */
    static boolean assisted(long hitAt, long killAt) {
        return killAt - hitAt <= ASSIST_MS;
    }

    /** Four times a second: the alarm of each team that has its defender and its bed. */
    @Override
    void quarter() {
        super.quarter();
        long now = System.currentTimeMillis();
        for (Team team : teams) {
            alarm(team, now);
        }
    }

    private void alarm(Team team, long now) {
        Gamer guard = holderOf(team, RbwRole.DEFENDER);
        MapPoint bed = team.bedPoint();
        Gamer intruder = guard == null || guard.eliminated || !team.bed || bed == null ? null : intruder(team, bed);
        if (intruder == null) {
            alarmOn.remove(team);
            return;
        }
        Long last = lastAlarm.get(team);
        if (alarmOn.contains(team) || last != null && now - last < ALARM_COOLDOWN_MS) {
            // rings already for this one, or rang a moment ago: it rings once that time is over, if they stay
            return;
        }
        alarmOn.add(team);
        lastAlarm.put(team, now);
        Player defender = Bukkit.getPlayer(guard.id);
        if (defender != null) {
            defender.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "ENEMY AT YOUR BED!", intruder.coloured());
            defender.playSound(defender.getLocation(), Sound.NOTE_PLING, 1f, 0.5f);
        }
        tellTeam(team, ChatColor.RED + "" + ChatColor.BOLD + "Alarm! " + intruder.coloured() + ChatColor.RED + " is at your bed.");
    }

    /** An enemy of this team in the game, near its bed; null if none. */
    private Gamer intruder(Team team, MapPoint bed) {
        for (Gamer other : gamers.values()) {
            if (other.team == team || other.eliminated || other.respawning || !present(other)) {
                continue;
            }
            Player player = Bukkit.getPlayer(other.id);
            if (player == null || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            Location at = player.getLocation();
            if (at.getWorld() == instance.world() && RbwRole.within(at.getX() - (bed.x() + 0.5), at.getY() - bed.y(),
                    at.getZ() - (bed.z() + 0.5), ALARM_RADIUS)) {
                return other;
            }
        }
        return null;
    }

    /** The number of this player's role now. */
    int statOf(RbwRole role, Gamer gamer) {
        switch (role) {
            case RUSHER:
                return gamer.beds;
            case BRIDGER:
                return blocks.getOrDefault(gamer.id, 0);
            case DEFENDER:
                return stops.getOrDefault(gamer.id, 0);
            default:
                return assists.getOrDefault(gamer.id, 0);
        }
    }

    // --- What the players read ------------------------------------------------------------------------

    /** The clock and the teams of Bed Fight, then the role, the kills and the number of the role. */
    @Override
    List<String> lines(Gamer viewer) {
        List<String> base = super.lines(viewer);
        List<String> lines = new ArrayList<>(base.subList(0, Math.min(base.size(), 3 + teams.size())));
        RbwRole role = roles.get(viewer.id);
        lines.add(ChatColor.WHITE + "Role: " + (role != null ? ChatColor.GOLD + role.title
                : ChatColor.GRAY + (choosing() ? "choose one" : "none")));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
        if (role != null) {
            lines.add(ChatColor.WHITE + role.statName + ": " + ChatColor.GREEN + statOf(role, viewer));
        }
        return lines;
    }

    /** The first killers, then each player's role and its number. */
    @Override
    List<String> endBoard() {
        List<String> lines = super.endBoard();
        List<String> report = new ArrayList<>();
        for (Team team : teams) {
            for (UUID member : team.members) {
                RbwRole role = roles.get(member);
                Gamer gamer = gamers.get(member);
                if (role != null && gamer != null) {
                    report.add("  " + ChatColor.GOLD + role.title + ChatColor.GRAY + " - " + gamer.coloured() + ChatColor.GRAY
                            + " - " + ChatColor.WHITE + RbwRole.statText(role, statOf(role, gamer)));
                }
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
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured() + ChatColor.GREEN
                + " team. Choose your role in the menu: each player of a team a different one, as in Ranked Bedwars.");
        for (RbwRole role : RbwRole.values()) {
            player.sendMessage(ChatColor.GOLD + role.title + ChatColor.GRAY + ": " + role.job + " (" + role.summary + ").");
        }
        player.sendMessage(ChatColor.GRAY + "Closed the menu? Right click to open it again. No role chosen at the start: one is"
                + " given. Then Bed Fight: the beds go at " + clock(BEDS_GONE_SECONDS) + ", a draw at " + clock(GAME_END_SECONDS)
                + ". /spawn takes you back to the lobby.");
    }
}
