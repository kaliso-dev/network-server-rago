package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;

/**
 * Living Bed (the third of Abel's list of new modes in the vault: no bed, the team respawns next to
 * its Captain while the Captain lives), 3v3 and 4v4 on its own map, the Rago Haven ({@link LivingBedMap}): a
 * game of Bed Wars (the generators, the shop, the upgrades and the traps of the plugin) with no bed.
 *
 * <p>During the countdown (living-bed.vote-secondes) each player votes for the Captain of their team
 * in a menu (a vote for oneself is to volunteer); at the start, the most votes win, a volunteer
 * before the others when it is tied, then chance; the order is the line of succession. Everyone sees
 * the Captains: a crown of gold dust over their head, a crown before their name, a banner of their
 * team on their head (no leather helmet: a point of armour less, its Protection kept), a Captain
 * Tracker (a compass) in every kit that points to the nearest enemy Captain, their health on the
 * sidebar. A Captain cannot buy an Invisibility Potion.
 *
 * <p>A dead player respawns after the usual time next to their Captain ({@link #safeSpot}: on solid
 * ground, two to living-bed.distance-max blocks away, the same height first, away from the nearest
 * enemy), but only while the Captain is on the ground and no enemy hit them for
 * living-bed.combat-secondes: else they wait for it at most living-bed.attente-max-secondes, then
 * respawn at their base. The Captain killed (or out of the game), the team's bed is broken: everyone
 * left in it, the former Captain too, is on their last life, and the killer gets the bed in their
 * stats. A Captain who leaves the server in a fight (an enemy hit them within the time a kill is credited, 10 s)
 * falls to that enemy; else the next one in the line of succession still in the game takes the
 * crown. At the time of the end of the beds (fin-des-lits), every Captain falls. The rest is Bed
 * Wars. Main thread only.
 */
final class LivingBedGame extends BedwarsGame {

    /** The countdown once every player has voted. */
    static final int READY_COUNTDOWN = 3;
    /** After the start of the game, when the menus of the vote open (the players are in the map). */
    static final long MENU_DELAY_TICKS = 10L;
    /** A rallying player never respawns nearer their Captain than this, across. */
    static final int RALLY_MIN = 2;
    /** At least this long between two "your Captain is under attack" of a team. */
    static final long ALERT_COOLDOWN_MS = 8_000L;
    static final String CROWN = "♛";
    static final String HEART = "❤";
    static final String TRACKER_NAME = ChatColor.GOLD + "Captain Tracker";
    private static final String CROSS = "✘";
    /** The gold of the crown over a Captain's head, as red, green, blue. */
    private static final float[] GOLD = {1f, 0.84f, 0.001f};

    private final BedwarsSettings.LivingBedRules living;
    private final Random random = new Random();
    /** Who voted for whom (a vote for oneself: a volunteer). */
    final Map<UUID, UUID> votes = new HashMap<>();
    /** The Captain of each team while it has one. */
    final Map<Team, UUID> captains = new HashMap<>();
    /** The line of succession of each team, from the vote: the first still in the game takes the crown of a Captain who left. */
    private final Map<Team, List<UUID>> succession = new HashMap<>();
    /** The dead who wait for their Captain to be out of a fight, until when. */
    private final Map<UUID, Long> waiting = new HashMap<>();
    /** Where a rallying player is about to respawn (read once by spawnOf). */
    private final Map<UUID, Location> rallyTo = new HashMap<>();
    /** When each team was last told its Captain is under attack. */
    private final Map<Team, Long> alerted = new HashMap<>();
    /** The last Captain of each team, for the end of the game. */
    private final Map<Team, UUID> crowned = new HashMap<>();
    /** How each Captain fell, for the end of the game. */
    private final Map<Team, String> fallen = new HashMap<>();
    /** Set at the start: nobody votes any more. */
    private boolean locked;

    LivingBedGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides);
        this.living = settings.livingBed();
    }

    /** Its own events: those of living-bed.evenements. */
    @Override
    int[] times() {
        return living.events();
    }

    // --- The vote ---------------------------------------------------------------------------------

    /** The countdown is the time of the vote. */
    @Override
    int countdownSeconds() {
        return living.voteSeconds;
    }

    @Override
    void begin() {
        super.begin();
        later(MENU_DELAY_TICKS, this::offerVotes);
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + "No bed here: your team respawns next to its " + ChatColor.GOLD + "Captain"
                + ChatColor.YELLOW + " while the Captain lives (at your base while an enemy is hitting them). Captain slain:"
                + " last lives for the whole team.");
        player.sendMessage(ChatColor.GRAY + "Vote for your Captain now (right click to see the vote again). Then hunt the enemy"
                + " Captain: your Captain Tracker points to them.");
    }

    /** True while the Captains may be voted for: the countdown before the game. */
    boolean choosing() {
        return phase == Phase.STARTING && !locked;
    }

    private void offerVotes() {
        if (!choosing()) {
            return;
        }
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && present(gamer) && !votes.containsKey(gamer.id)) {
                openVote(player, gamer);
            }
        }
    }

    /** The players of this team still in the game. */
    private List<UUID> here(Team team) {
        List<UUID> here = new ArrayList<>();
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            if (gamer != null && !gamer.eliminated && present(gamer)) {
                here.add(member);
            }
        }
        return here;
    }

    /** The votes for this player among the players of their team still in the game. */
    private int votesFor(UUID candidate) {
        Gamer gamer = gamers.get(candidate);
        if (gamer == null) {
            return 0;
        }
        List<UUID> here = here(gamer.team);
        int count = 0;
        for (Map.Entry<UUID, UUID> vote : votes.entrySet()) {
            if (candidate.equals(vote.getValue()) && here.contains(vote.getKey())) {
                count++;
            }
        }
        return count;
    }

    private void openVote(Player player, Gamer gamer) {
        final List<UUID> mates = here(gamer.team);
        List<ItemStack> options = new ArrayList<>();
        UUID mine = votes.get(gamer.id);
        for (UUID mate : mates) {
            Gamer candidate = gamers.get(mate);
            boolean self = mate.equals(gamer.id);
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Votes: " + ChatColor.WHITE + votesFor(mate));
            lore.add(ChatColor.GRAY + (self ? "Vote for yourself to volunteer:" : "The Captain is your team's bed:"));
            lore.add(ChatColor.GRAY + (self ? "a tie goes to a volunteer." : "you respawn at their side."));
            lore.add("");
            lore.add(mate.equals(mine) ? ChatColor.GREEN + "Your vote" : ChatColor.YELLOW + "Click to vote");
            options.add(ChoiceMenu.option(Material.SKULL_ITEM, (short) 3, (mate.equals(mine) ? ChatColor.GREEN : ChatColor.GOLD)
                    + candidate.name + (self ? ChatColor.GRAY + " (you)" : ""), lore));
        }
        ChoiceMenu.open(player, "Vote for your Captain", options, (who, index) -> vote(who, mates.get(index)));
    }

    /** The player votes for this teammate: the team is told, the menus made again; once everyone voted, the countdown short. */
    private void vote(Player player, UUID choice) {
        Gamer gamer = gamers.get(player.getUniqueId());
        Gamer candidate = gamers.get(choice);
        if (gamer == null || candidate == null || !choosing() || candidate.team != gamer.team) {
            player.closeInventory();
            return;
        }
        if (choice.equals(votes.get(gamer.id))) {
            player.closeInventory();
            return;
        }
        votes.put(gamer.id, choice);
        player.closeInventory();
        player.playSound(player.getLocation(), Sound.ORB_PICKUP, 1f, 1f);
        tellTeam(gamer.team, gamer.coloured() + ChatColor.YELLOW + (choice.equals(gamer.id) ? " volunteers to be the Captain."
                : " votes for " + candidate.coloured() + ChatColor.YELLOW + "."));
        for (UUID member : gamer.team.members) {
            Gamer mate = gamers.get(member);
            Player other = Bukkit.getPlayer(member);
            if (mate != null && mate != gamer && other != null && present(mate) && ChoiceMenu.isOpen(other)) {
                openVote(other, mate);
            }
        }
        sidebars();
        if (everyoneVoted()) {
            shortenCountdown(READY_COUNTDOWN);
        }
    }

    private boolean everyoneVoted() {
        for (Gamer gamer : present()) {
            if (!votes.containsKey(gamer.id)) {
                return false;
            }
        }
        return true;
    }

    /** A line to the players of a team still in the game. */
    private void tellTeam(Team team, String line) {
        for (UUID member : team.members) {
            Gamer mate = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (mate != null && player != null && present(mate)) {
                player.sendMessage(line);
            }
        }
    }

    /**
     * The order of the players of a team after the vote: the most votes first (only those of the
     * team's players count, for one of them), a volunteer (who voted for themself) before the others
     * when it is tied, then chance. The first is the Captain, the others the line of succession.
     */
    static List<UUID> rank(List<UUID> members, Map<UUID, UUID> votes, Random random) {
        List<UUID> order = new ArrayList<>(members);
        Collections.shuffle(order, random);
        final Map<UUID, Integer> count = new HashMap<>();
        for (Map.Entry<UUID, UUID> vote : votes.entrySet()) {
            if (members.contains(vote.getKey()) && members.contains(vote.getValue())) {
                count.merge(vote.getValue(), 1, Integer::sum);
            }
        }
        order.sort((a, b) -> {
            int byVotes = Integer.compare(count.getOrDefault(b, 0), count.getOrDefault(a, 0));
            if (byVotes != 0) {
                return byVotes;
            }
            return Boolean.compare(b.equals(votes.get(b)), a.equals(votes.get(a)));
        });
        return order;
    }

    /** A right click while the vote is on: the menu again; the Tracker in the game: where the Captains are. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer != null && choosing()) {
            openVote(player, gamer);
            return true;
        }
        if (gamer != null && phase == Phase.PLAYING && isTracker(item)) {
            report(player, gamer);
            return true;
        }
        return super.use(player, item);
    }

    /** The game is on: each team's Captain is elected, the menus close. */
    @Override
    void started() {
        super.started();
        locked = true;
        List<String> roll = new ArrayList<>();
        for (Team team : teams) {
            List<UUID> here = here(team);
            for (UUID member : here) {
                Player player = Bukkit.getPlayer(member);
                if (player != null && ChoiceMenu.isOpen(player)) {
                    player.closeInventory();
                }
            }
            if (here.isEmpty()) {
                continue;
            }
            List<UUID> order = rank(here, votes, random);
            succession.put(team, new ArrayList<>(order));
            Gamer captain = gamers.get(order.get(0));
            int count = votesFor(captain.id);
            crown(team, captain);
            roll.add(team.color.coloured() + ChatColor.GRAY + ": " + ChatColor.GOLD + CROWN + " " + captain.coloured()
                    + ChatColor.GRAY + " (" + count + (count == 1 ? " vote)" : " votes)"));
        }
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "CAPTAINS > " + String.join(ChatColor.GRAY + ", ", roll), null);
        sidebars();
    }

    // --- The Captains -----------------------------------------------------------------------------

    /** The Captain of this team, or null (none chosen yet, or fallen). */
    Gamer captainOf(Team team) {
        UUID id = captains.get(team);
        return id == null ? null : gamers.get(id);
    }

    boolean isCaptain(Gamer gamer) {
        return gamer != null && gamer.id.equals(captains.get(gamer.team));
    }

    /** What shows before a Captain's name: the team's letter, a gold crown, the name in the team's colour (16 characters at most). */
    static String captainTag(TeamColor color) {
        return color.letter() + " " + ChatColor.GOLD + CROWN + color.chat();
    }

    /** This player takes the crown of their team: marked for everyone, told with their team. */
    private void crown(Team team, Gamer gamer) {
        captains.put(team, gamer.id);
        crowned.put(team, gamer.id);
        Player player = Bukkit.getPlayer(gamer.id);
        if (player != null && present(gamer)) {
            plugin.lobby().setGameNameTag(player, captainTag(team.color));
            if (!gamer.respawning && !gamer.eliminated) {
                wearArmor(player, gamer);
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
            }
            player.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + "YOU ARE THE CAPTAIN",
                    ChatColor.YELLOW + "Your team respawns at your side: stay alive!");
            player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);
        }
        for (UUID member : team.members) {
            Gamer mate = gamers.get(member);
            Player other = Bukkit.getPlayer(member);
            if (mate != null && mate != gamer && other != null && present(mate)) {
                other.sendTitle(ChatColor.GOLD + "CAPTAIN: " + gamer.coloured(), ChatColor.YELLOW + "You respawn at their side: protect them!");
            }
        }
    }

    /**
     * The Captain of this team is no more: its bed is broken (its players on their last life), the
     * former Captain marked as the others; the author, if any, gets the bed in their stats. How: what
     * follows the Captain's name in the line ("was slain by ", " left the game"...).
     */
    void captainFalls(Team team, Gamer author, String how) {
        Gamer captain = captainOf(team);
        captains.remove(team);
        if (!team.bed) {
            return;
        }
        team.bed = false;
        String name = captain == null ? team.color.coloured() + " Captain" : team.color.coloured() + " Captain "
                + captain.coloured();
        int count = 0;
        if (author != null) {
            author.beds++;
            count = plugin.lobby().recordBedBroken(modeId, author.id);
        }
        fallen.put(team, author == null ? ChatColor.GRAY + "fell" : ChatColor.GRAY + "slain by " + author.coloured());
        if (captain != null) {
            Player player = Bukkit.getPlayer(captain.id);
            if (player != null && present(captain)) {
                plugin.lobby().setGameNameTag(player, team.color.letter() + " " + team.color.chat());
                if (!captain.respawning && !captain.eliminated) {
                    wearArmor(player, captain);
                }
            }
        }
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "CAPTAIN DOWN > " + name + ChatColor.GRAY + how
                + (author == null ? "" : author.coloured() + (count > 0 ? ChatColor.GRAY + "'s bed " + ChatColor.YELLOW + "#"
                + KillLines.count(count) : "")) + ChatColor.GRAY + "!", null);
        for (Gamer other : gamers.values()) {
            Player player = Bukkit.getPlayer(other.id);
            if (player == null || host.gameOf(other.id) != this) {
                continue;
            }
            player.playSound(player.getLocation(), Sound.ENDERDRAGON_GROWL, 1f, 1f);
            if (other.team == team) {
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "CAPTAIN DOWN!", ChatColor.WHITE + "You will no longer respawn!");
            }
        }
        sidebars();
    }

    /** A death: the Captain's breaks the team's bed. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        waiting.remove(victim.id);
        rallyTo.remove(victim.id);
        if (isCaptain(victim)) {
            captainFalls(victim.team, author, author == null ? " has fallen" : " was slain by ");
        }
    }

    /** At the end of the beds, every Captain falls; the other events as in Bed Wars. */
    @Override
    void events() {
        int[] times = rules.times(times());
        if (seconds != times[4]) {
            super.events();
            return;
        }
        for (Team team : teams) {
            if (team.bed) {
                captainFalls(team, null, " stepped down");
            }
        }
        broadcast(ChatColor.RED + "" + ChatColor.BOLD + "All Captains have fallen! " + ChatColor.WHITE + "Nobody respawns any more.",
                Sound.ENDERDRAGON_GROWL);
        title(ChatColor.RED + "" + ChatColor.BOLD + "CAPTAINS FALLEN", ChatColor.WHITE + "Nobody respawns any more!");
    }

    /**
     * A player left the game. A Captain in a fight (an enemy hit them within the credit of a kill)
     * falls to that enemy; else the next of the line of succession still in the game takes the
     * crown; none left, the Captain falls.
     */
    @Override
    void left(Gamer gamer) {
        super.left(gamer);
        waiting.remove(gamer.id);
        rallyTo.remove(gamer.id);
        if (choosing()) {
            votes.remove(gamer.id);
            if (!present().isEmpty() && everyoneVoted()) {
                shortenCountdown(READY_COUNTDOWN);
            }
            return;
        }
        Team team = gamer.team;
        if (!isCaptain(gamer) || phase != Phase.PLAYING) {
            return;
        }
        Gamer foe = gamer.lastDamager == null ? null : gamers.get(gamer.lastDamager);
        if (foe != null && foe.team != team && System.currentTimeMillis() - gamer.lastDamageAt < CREDIT_MS) {
            captainFalls(team, foe, " fled the fight: the kill goes to ");
            return;
        }
        Gamer heir = heirOf(team);
        if (heir == null) {
            captainFalls(team, null, " left the game");
            return;
        }
        crown(team, heir);
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "CAPTAIN > " + gamer.coloured() + ChatColor.GRAY + " left: "
                + heir.coloured() + ChatColor.GRAY + " is the new " + team.color.coloured() + " Captain" + ChatColor.GRAY + ".",
                Sound.NOTE_PLING);
        sidebars();
    }

    /** The first of the line of succession of this team still in the game, or null. */
    private Gamer heirOf(Team team) {
        List<UUID> line = succession.get(team);
        if (line == null) {
            return null;
        }
        for (UUID id : line) {
            Gamer gamer = gamers.get(id);
            if (gamer != null && !gamer.eliminated && present(gamer)) {
                return gamer;
            }
        }
        return null;
    }

    /** A Captain wears the banner of their team (its Protection on it) instead of the leather helmet. */
    @Override
    void wearArmor(Player player, Gamer gamer) {
        super.wearArmor(player, gamer);
        if (isCaptain(gamer)) {
            player.getInventory().setHelmet(banner(gamer.team.color, armourProtection(gamer)));
        }
    }

    /** The banner of a Captain: the team's colour, a gold crown on its top, the team's Protection on it. */
    @SuppressWarnings("deprecation") // DyeColor#getDyeData: the item's own colour in 1.8
    static ItemStack banner(TeamColor color, int protection) {
        DyeColor dye = CaptureTheFlagGame.dye(color);
        ItemStack item = new ItemStack(Material.BANNER, 1, dye.getDyeData());
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BannerMeta) {
            ((BannerMeta) meta).setBaseColor(dye);
            ((BannerMeta) meta).addPattern(new Pattern(DyeColor.YELLOW, PatternType.TRIANGLES_TOP));
        }
        if (meta != null) {
            meta.setDisplayName(color.chat() + "Captain's Banner");
            if (protection > 0) {
                meta.addEnchant(Enchantment.PROTECTION_ENVIRONMENTAL, protection, true);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /** A Captain cannot turn invisible: everyone must see them. */
    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        if (isCaptain(gamer) && "invisibility".equals(item.id())) {
            return "A Captain cannot turn invisible: everyone must see you.";
        }
        return super.cannotBuy(gamer, item);
    }

    /** A hit on a Captain by an enemy: their team hears it (not more than once in a while). */
    @Override
    void hit(Gamer victim, Gamer attacker) {
        boolean wasCalm = calm(victim.lastDamageAt, System.currentTimeMillis(), living.combatSeconds);
        super.hit(victim, attacker);
        if (!isCaptain(victim) || !wasCalm || phase != Phase.PLAYING) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = alerted.get(victim.team);
        if (last != null && now - last < ALERT_COOLDOWN_MS) {
            return;
        }
        alerted.put(victim.team, now);
        for (UUID member : victim.team.members) {
            Gamer mate = gamers.get(member);
            Player player = Bukkit.getPlayer(member);
            if (mate != null && mate != victim && player != null && present(mate)) {
                player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "Your Captain is under attack! " + ChatColor.GRAY
                        + "No respawn at their side while they fight.");
                player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 0.5f);
            }
        }
    }

    /** True if a Captain last hit by an enemy at this time is out of the fight now. */
    static boolean calm(long lastHitAt, long now, int combatSeconds) {
        return now - lastHitAt >= combatSeconds * 1000L;
    }

    // --- The respawns -----------------------------------------------------------------------------

    /**
     * The respawn time is over: next to the Captain if they can take them; else, while they live,
     * the player waits for it (living-bed.attente-max-secondes at most); else at the base.
     */
    @Override
    void respawn(Player player, Gamer gamer) {
        Gamer captain = captainOf(gamer.team);
        if (phase != Phase.PLAYING || captain == null || captain == gamer) {
            atBase(player, gamer, false);
            return;
        }
        Location spot = rallySpot(captain);
        if (spot != null) {
            rally(player, gamer, captain, spot);
            return;
        }
        if (living.maxWaitSeconds <= 0) {
            atBase(player, gamer, true);
            return;
        }
        waiting.put(gamer.id, System.currentTimeMillis() + living.maxWaitSeconds * 1000L);
        player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "CAPTAIN UNDER ATTACK",
                ChatColor.YELLOW + "Waiting to rally... base in " + ChatColor.RED + living.maxWaitSeconds + ChatColor.YELLOW + "s");
    }

    private void rally(Player player, Gamer gamer, Gamer captain, Location spot) {
        waiting.remove(gamer.id);
        rallyTo.put(gamer.id, spot);
        super.respawn(player, gamer);
        player.sendTitle(ChatColor.GREEN + "" + ChatColor.BOLD + "RALLIED!", ChatColor.GOLD + "At the side of " + captain.coloured());
        player.getWorld().playSound(spot, Sound.ENDERMAN_TELEPORT, 1f, 1.4f);
        Player leader = Bukkit.getPlayer(captain.id);
        if (leader != null) {
            leader.sendMessage(gamer.coloured() + ChatColor.GRAY + " rallied to you.");
        }
    }

    private void atBase(Player player, Gamer gamer, boolean captainBusy) {
        waiting.remove(gamer.id);
        rallyTo.remove(gamer.id);
        super.respawn(player, gamer);
        if (captainBusy) {
            player.sendMessage(ChatColor.YELLOW + "Your Captain was in a fight: you respawned at your base.");
        }
    }

    /** Where a player who has just respawned stands: at their Captain's side when they rally, else on their spawn. */
    @Override
    Location spawnOf(Gamer gamer) {
        Location rally = rallyTo.remove(gamer.id);
        return rally != null ? rally : super.spawnOf(gamer);
    }

    /**
     * Where a teammate would respawn at this Captain's side now, or null: the Captain in the game,
     * standing on the ground, out of a fight, and a safe place near them.
     */
    private Location rallySpot(Gamer captain) {
        Player player = Bukkit.getPlayer(captain.id);
        if (player == null || !present(captain) || captain.eliminated || captain.respawning || !player.isOnGround()
                || !calm(captain.lastDamageAt, System.currentTimeMillis(), living.combatSeconds)) {
            return null;
        }
        Location at = player.getLocation();
        final World world = at.getWorld();
        int[] enemy = null;
        double nearest = Double.MAX_VALUE;
        for (Gamer other : gamers.values()) {
            Player foe = Bukkit.getPlayer(other.id);
            if (other.team == captain.team || other.eliminated || other.respawning || foe == null || !present(other)
                    || !foe.getWorld().equals(world)) {
                continue;
            }
            double d = foe.getLocation().distanceSquared(at);
            if (d < nearest) {
                nearest = d;
                enemy = new int[] {foe.getLocation().getBlockX(), foe.getLocation().getBlockY(), foe.getLocation().getBlockZ()};
            }
        }
        int[] spot = safeSpot(at.getBlockX(), at.getBlockY(), at.getBlockZ(), living.maxDistance,
                (x, y, z) -> world.getBlockAt(x, y, z).getType(), enemy);
        if (spot == null) {
            return null;
        }
        double dx = at.getX() - (spot[0] + 0.5);
        double dz = at.getZ() - (spot[2] + 0.5);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return new Location(world, spot[0] + 0.5, spot[1], spot[2] + 0.5, yaw, 0f);
    }

    /** The blocks of a world, by place. */
    interface Blocks {
        Material at(int x, int y, int z);
    }

    /** True if a player may stand on this block: solid, whole and harmless. */
    static boolean floor(Material material) {
        return material != null && material.isSolid() && material != Material.CACTUS && material != Material.BARRIER
                && !material.name().contains("FENCE") && material != Material.COBBLE_WALL;
    }

    /** True if a player's feet or head may be in this block: nothing solid, no liquid, fire or web. */
    static boolean free(Material material) {
        if (material == null || material == Material.AIR) {
            return true;
        }
        switch (material) {
            case WATER:
            case STATIONARY_WATER:
            case LAVA:
            case STATIONARY_LAVA:
            case FIRE:
            case WEB:
            case PORTAL:
            case ENDER_PORTAL:
                return false;
            default:
                return !material.isSolid();
        }
    }

    /** The heights tried around a Captain, the same one first. */
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};

    /**
     * Where a player respawns at the side of a Captain whose feet are in the block (cx, cy, cz): the
     * free place for the feet and the head, on a floor, from {@value #RALLY_MIN} to maxDistance
     * blocks away across, at most two higher or lower. The best has the most floor around it (the
     * void kills), then the same height, then the farthest from the nearest enemy (at x, y, z; null:
     * none), then the nearest to the Captain. Null if none.
     */
    static int[] safeSpot(int cx, int cy, int cz, int maxDistance, Blocks blocks, int[] enemy) {
        int[] best = null;
        double bestScore = -Double.MAX_VALUE;
        for (int dy : HEIGHTS) {
            for (int dx = -maxDistance; dx <= maxDistance; dx++) {
                for (int dz = -maxDistance; dz <= maxDistance; dz++) {
                    double across = Math.sqrt(dx * dx + dz * dz);
                    if (across < RALLY_MIN || across > maxDistance) {
                        continue;
                    }
                    int x = cx + dx;
                    int y = cy + dy;
                    int z = cz + dz;
                    if (!floor(blocks.at(x, y - 1, z)) || !free(blocks.at(x, y, z)) || !free(blocks.at(x, y + 1, z))) {
                        continue;
                    }
                    int ground = 0;
                    for (int ax = -1; ax <= 1; ax++) {
                        for (int az = -1; az <= 1; az++) {
                            if (floor(blocks.at(x + ax, y - 1, z + az))) {
                                ground++;
                            }
                        }
                    }
                    double away = 0;
                    if (enemy != null) {
                        double ex = x - enemy[0];
                        double ey = y - enemy[1];
                        double ez = z - enemy[2];
                        away = Math.min(8, Math.sqrt(ex * ex + ey * ey + ez * ez));
                    }
                    double score = ground * 100 - Math.abs(dy) * 20 + away * 2 - across;
                    if (score > bestScore) {
                        bestScore = score;
                        best = new int[] {x, y, z};
                    }
                }
            }
        }
        return best;
    }

    /** Four times a second: the waiting dead, the crowns (and no Captain invisible), the Trackers. */
    @Override
    void quarter() {
        super.quarter();
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Long> entry : new ArrayList<>(waiting.entrySet())) {
            Gamer gamer = gamers.get(entry.getKey());
            Player player = Bukkit.getPlayer(entry.getKey());
            if (gamer == null || player == null || !present(gamer) || gamer.eliminated || !gamer.respawning) {
                waiting.remove(entry.getKey());
                continue;
            }
            Gamer captain = captainOf(gamer.team);
            Location spot = captain == null || captain == gamer ? null : rallySpot(captain);
            if (spot != null) {
                rally(player, gamer, captain, spot);
            } else if (captain == null || captain == gamer || now >= entry.getValue()) {
                atBase(player, gamer, captain != null && captain != gamer);
            }
            if (phase != Phase.PLAYING) {
                return;
            }
        }
        for (Map.Entry<Team, UUID> entry : captains.entrySet()) {
            Gamer gamer = gamers.get(entry.getValue());
            Player player = Bukkit.getPlayer(entry.getValue());
            if (gamer == null || player == null || gamer.respawning || gamer.eliminated || !present(gamer)) {
                continue;
            }
            if (player.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
                // drunk before the crown (an heir): a Captain is always seen
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
                player.sendMessage(ChatColor.RED + "A Captain cannot turn invisible: everyone must see you.");
            }
            crownOver(player);
        }
        aimTrackers();
    }

    /** The crown of gold dust over a Captain's head, seen from afar. */
    private static void crownOver(Player player) {
        Location head = player.getLocation().add(0, 2.35, 0);
        double turn = (System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2;
        for (int i = 0; i < 6; i++) {
            double angle = turn + i * Math.PI / 3;
            Location point = head.clone().add(Math.cos(angle) * 0.35, 0, Math.sin(angle) * 0.35);
            player.getWorld().spigot().playEffect(point, Effect.COLOURED_DUST, 0, 0, GOLD[0], GOLD[1], GOLD[2], 1f, 0, 64);
        }
    }

    /** Each second: the waiting dead are told how long they still wait. */
    @Override
    void everySecond() {
        super.everySecond();
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Long> entry : waiting.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                long left = Math.max(1, (entry.getValue() - now + 999) / 1000);
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "CAPTAIN UNDER ATTACK",
                        ChatColor.YELLOW + "Waiting to rally... base in " + ChatColor.RED + left + ChatColor.YELLOW + "s");
            }
        }
    }

    // --- The Trackers -----------------------------------------------------------------------------

    /** The kit of Bed Wars, with the Captain Tracker. */
    @Override
    void giveKit(Player player, Gamer gamer) {
        bedwarsKit(player, gamer);
        give(player, gamer, trackerItem(), null);
        player.updateInventory();
    }

    static ItemStack trackerItem() {
        ItemStack tracker = new ItemStack(Material.COMPASS);
        ItemMeta meta = tracker.getItemMeta();
        meta.setDisplayName(TRACKER_NAME);
        meta.setLore(Arrays.asList(ChatColor.GRAY + "It points to the nearest", ChatColor.GRAY + "enemy Captain. Right click:",
                ChatColor.GRAY + "where the Captains are."));
        tracker.setItemMeta(meta);
        return tracker;
    }

    static boolean isTracker(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS || !item.hasItemMeta()) {
            return false;
        }
        return TRACKER_NAME.equals(item.getItemMeta().getDisplayName());
    }

    /** The nearest enemy Captain in the game to this place, or null. */
    private Gamer nearestEnemyCaptain(Gamer gamer, Location from) {
        Gamer best = null;
        double nearest = Double.MAX_VALUE;
        for (Map.Entry<Team, UUID> entry : captains.entrySet()) {
            if (entry.getKey() == gamer.team) {
                continue;
            }
            Gamer captain = gamers.get(entry.getValue());
            Player player = Bukkit.getPlayer(entry.getValue());
            if (captain == null || player == null || !present(captain) || !player.getWorld().equals(from.getWorld())) {
                continue;
            }
            double d = player.getLocation().distanceSquared(from);
            if (d < nearest) {
                nearest = d;
                best = captain;
            }
        }
        return best;
    }

    /** Each player's Tracker points to the nearest enemy Captain, else to their spawn. */
    private void aimTrackers() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || gamer.eliminated || gamer.respawning || !present(gamer)) {
                continue;
            }
            Gamer target = nearestEnemyCaptain(gamer, player.getLocation());
            Player captain = target == null ? null : Bukkit.getPlayer(target.id);
            player.setCompassTarget(captain != null ? captain.getLocation() : super.spawnOf(gamer));
        }
    }

    /** A right click with the Tracker: where each Captain is, from the player. */
    private void report(Player player, Gamer gamer) {
        for (Team team : teams) {
            Gamer captain = captainOf(team);
            Player there = captain == null ? null : Bukkit.getPlayer(captain.id);
            String who = team == gamer.team ? "Your Captain" : team.color.displayName() + " Captain";
            if (there == null || !present(captain)) {
                player.sendMessage(team.color.chat() + who + ChatColor.GRAY + ": " + ChatColor.RED + "none, last lives.");
            } else if (captain == gamer) {
                player.sendMessage(ChatColor.GOLD + "You are the Captain: stay alive!");
            } else {
                long blocks = there.getWorld().equals(player.getWorld())
                        ? Math.round(there.getLocation().distance(player.getLocation())) : -1;
                player.sendMessage(team.color.chat() + who + ChatColor.GRAY + ": " + captain.coloured() + ChatColor.GRAY + ", "
                        + (captain.respawning ? "respawning" : health(there) + ChatColor.GRAY
                        + (blocks >= 0 ? ", " + blocks + " blocks away" : "")) + ".");
            }
        }
    }

    /** A player's health as the sidebar shows it: "18❤", green, yellow or red. */
    static String health(Player player) {
        int points = (int) Math.ceil(player.getHealth());
        ChatColor colour = points > 12 ? ChatColor.GREEN : points > 6 ? ChatColor.YELLOW : ChatColor.RED;
        return colour + "" + points + HEART;
    }

    // --- The sidebar and the end ------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Vote for your Captain!" : nextEvent());
        lines.add("");
        for (Team team : teams) {
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": " + state(team)
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add("");
        lines.add(captainLine(viewer));
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + viewer.kills);
        lines.add(ChatColor.WHITE + "Final Kills: " + ChatColor.GREEN + viewer.finalKills);
        return lines;
    }

    /** A team on the sidebar: its Captain's health while it has one, else its players left. */
    private String state(Team team) {
        if (phase == Phase.STARTING) {
            return ChatColor.GRAY + "voting";
        }
        Gamer captain = captainOf(team);
        Player player = captain == null ? null : Bukkit.getPlayer(captain.id);
        if (captain != null && player != null && present(captain)) {
            return ChatColor.GOLD + CROWN + " " + health(player);
        }
        int alive = 0;
        for (UUID member : team.members) {
            if (!gamers.get(member).eliminated) {
                alive++;
            }
        }
        return alive > 0 ? ChatColor.GREEN + "" + alive : ChatColor.RED + CROSS;
    }

    private String captainLine(Gamer viewer) {
        if (phase == Phase.STARTING) {
            UUID vote = votes.get(viewer.id);
            Gamer chosen = vote == null ? null : gamers.get(vote);
            return ChatColor.WHITE + "Your vote: " + (chosen == null ? ChatColor.GRAY + "right click" : chosen.coloured());
        }
        Gamer captain = captainOf(viewer.team);
        if (captain == null) {
            return ChatColor.RED + "No Captain: last life!";
        }
        if (captain == viewer) {
            return ChatColor.GOLD + "" + ChatColor.BOLD + "You are the Captain!";
        }
        Player there = Bukkit.getPlayer(captain.id);
        Player self = Bukkit.getPlayer(viewer.id);
        String far = "";
        if (there != null && self != null && there.getWorld().equals(self.getWorld()) && !viewer.respawning && !viewer.eliminated) {
            far = ChatColor.GRAY + " " + Math.round(there.getLocation().distance(self.getLocation())) + "m";
        }
        return ChatColor.WHITE + "Captain: " + ChatColor.GOLD + captain.name + far;
    }

    /** The next timed event and when, the end of the beds named for the Captains. */
    private String nextEvent() {
        int[] times = rules.times(times());
        String[] names = {"Diamond II", "Emerald II", "Diamond III", "Emerald III", "Captains Fall", "Game End"};
        for (int i = 0; i < times.length; i++) {
            if (times[i] > seconds) {
                return ChatColor.WHITE + names[i] + " in " + ChatColor.GREEN + clock(times[i] - seconds);
            }
        }
        return ChatColor.WHITE + "Game End";
    }

    /** The killers, then each team's Captain and their fate. */
    @Override
    List<String> endBoard() {
        List<String> lines = new ArrayList<>(super.endBoard());
        for (Team team : teams) {
            UUID last = crowned.get(team);
            if (last == null) {
                continue;
            }
            Gamer first = gamers.get(last);
            String fate = captains.containsKey(team) ? ChatColor.GREEN + "still standing" : fallen.get(team);
            lines.add("  " + team.color.coloured() + " Captain" + ChatColor.GRAY + " - " + first.coloured() + ChatColor.GRAY + " - "
                    + (fate == null ? ChatColor.GRAY + "fell" : fate));
        }
        return lines;
    }

    @Override
    String summaryLine(Gamer gamer) {
        return ChatColor.GRAY + "  You: " + gamer.kills + " kills, " + gamer.finalKills + " final kills, " + gamer.beds
                + " Captains slain";
    }
}
