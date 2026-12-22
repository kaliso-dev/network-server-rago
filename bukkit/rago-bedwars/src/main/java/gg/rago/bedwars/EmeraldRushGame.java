package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Emerald Rush+ (Abel, 2/12: the Emerald Rush of Minemen, « plus Bedwars »), 1v1, 2v2 or 3v3 on
 * its own map, the Rago Quarry ({@link EmeraldRushMap}). Each team has lives
 * (emerald-rush.vies-depart), shared by its players, and an emerald block at its bed point, to defend
 * as a bed. The generator of the Quarry, in the middle (the map's emeralds), gives an emerald every
 * milieu-secondes, that of the Geode of each team, beside its camp (the map's diamonds), every
 * cote-secondes; emeralds brought back next to the team's emerald block give lives (one for
 * emeraudes-par-vie of them). Each life starts with the kit: the armour, the wooden sword, a wooden
 * pickaxe at least and laine-depart wool. A death costs the team a life; the emerald block broken
 * too (two in the overtime), and it comes back, bare, retour-bloc-secondes later. The shop of the
 * island is paid in lives. A team with no life left is out at the next death of each player; the
 * last team standing wins, or at fin-secondes the one with the most lives. Main thread only.
 */
final class EmeraldRushGame extends BedwarsGame {

    /** How close to the team's emerald block a player brings their emeralds back. */
    static final double DEPOSIT = 3.5;
    /** The most emeralds waiting at a generator of the middle, at one of a diamond island. */
    private static final int MID_MAX = 8;
    private static final int SIDE_MAX = 4;

    private final BedwarsSettings.EmeraldRushRules rush;
    /** The lives of each team. */
    final Map<Team, Integer> lives = new LinkedHashMap<>();
    /** The emeralds brought back by each team that do not make a life yet. */
    private final Map<Team, Integer> stash = new LinkedHashMap<>();
    /** Where the emerald block of each team stands (where its bed was). */
    private final Map<Team, Block> emeraldBlocks = new LinkedHashMap<>();

    EmeraldRushGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        super(plugin, host, instance, modeId, modeName, sides,
                plugin.catalog().only(plugin.settings().emeraldRush().shop.keySet())
                        .withItems(GameItem.sold(offered(plugin, modeId))));
        this.rush = plugin.settings().emeraldRush();
        for (Team team : teams) {
            lives.put(team, rush.startLives);
            stash.put(team, 0);
        }
    }

    /** The shop and the generators of emeralds, but no forge: everything is bought with lives. */
    @Override
    boolean upgrades() {
        return false;
    }

    @Override
    void economyUp(List<Team> islands) {
        World world = instance.world();
        BedwarsMap map = instance.map();
        npcsUp(islands);
        for (MapPoint point : map.emeralds()) {
            emeralds.add(new Generator(point.in(world), Material.EMERALD,
                    new BedwarsSettings.Rate(rush.midSeconds * 20, MID_MAX), "Emerald"));
        }
        for (MapPoint point : map.diamonds()) {
            emeralds.add(new Generator(point.in(world), Material.EMERALD,
                    new BedwarsSettings.Rate(rush.sideSeconds * 20, SIDE_MAX), "Emerald"));
        }
        generators.addAll(emeralds);
        for (Generator generator : generators) {
            generator.showText();
        }
    }

    /** The beds go (a map of Bed Wars has some); an emerald block of each team stands at its bed point. */
    @Override
    void setUp() {
        World world = instance.world();
        for (Team team : teams) {
            MapPoint point = team.bedPoint();
            if (point == null) {
                continue;
            }
            Block foot = point.blockIn(world);
            for (Block half : Instance.bedOf(foot)) {
                half.setType(Material.AIR, false);
            }
            instance.build(foot, Material.EMERALD_BLOCK, (byte) 0);
            emeraldBlocks.put(team, foot);
        }
    }

    /**
     * The kit of each life (Abel, 13/12: « il faut un quit de base, 64 block Pioche en Bois et épée
     * en bois »): the armour and the wooden sword of Bed Wars, the pickaxe ({@link #kitPickaxe}), and
     * laine-depart wool of the team, to bridge to the emeralds before buying anything.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        gamer.pickaxe = kitPickaxe(gamer.pickaxe);
        bedwarsKit(player, gamer);
        if (rush.startWool > 0) {
            give(player, gamer, new ItemStack(Material.WOOL, rush.startWool, gamer.team.color.woolData()),
                    ShopItem.Category.BLOCKS);
        }
        // the Bed Lock of each life, while the emerald block stands (the Decoy, the Recall: in the shop)
        giveItems(player, gamer, false);
        player.updateInventory();
    }

    /**
     * The tier of the pickaxe a life starts with: the wooden one (0) at least, kept for good; one
     * bought loses a tier at each death, as in Bed Wars, down to it.
     */
    static int kitPickaxe(int tier) {
        return Math.max(0, tier);
    }

    // --- Lives ------------------------------------------------------------------------------------

    /** With no life left, a death is the last. */
    @Override
    boolean finalDeath(Gamer gamer) {
        return lives.get(gamer.team) <= 0;
    }

    /** A death costs the team a life. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        if (!finalKill) {
            lose(victim.team, 1, victim.coloured() + ChatColor.GRAY + " died");
        }
    }

    /** The team loses lives (never under 0); who must know hears it. */
    private void lose(Team team, int count, String why) {
        int left = Math.max(0, lives.get(team) - count);
        lives.put(team, left);
        team.bed = left > 0;
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.sendMessage(why + ChatColor.RED + ": -" + count + (count > 1 ? " lives" : " life") + ChatColor.GRAY
                        + " (" + left + " left)");
            }
        }
        if (left == 0) {
            broadcast(team.color.coloured() + ChatColor.RED + " has no life left: their next deaths are final!",
                    Sound.WITHER_SPAWN);
        }
        sidebars();
    }

    /** Lives for the emeralds brought back, and the emeralds left over for the next one. */
    static int[] livesFor(int stashed, int brought, int perLife) {
        int all = stashed + brought;
        return new int[] {all / perLife, all % perLife};
    }

    // --- The emerald block ------------------------------------------------------------------------

    /** What the Bed Lock locks here: the team's emerald block. */
    @Override
    String objectiveName() {
        return "emerald block";
    }

    /** The emerald block of a team while it stands, for the Bed Lock. */
    @Override
    Block objective(Team team) {
        Block block = emeraldBlocks.get(team);
        return block != null && block.getType() == Material.EMERALD_BLOCK ? block : null;
    }

    /** The emerald block of a team counts as its bed: the host gives its breaking to {@link #breakBed}. */
    @Override
    Team bedTeam(Block block) {
        for (Map.Entry<Team, Block> entry : emeraldBlocks.entrySet()) {
            if (entry.getValue().equals(block) && block.getType() == Material.EMERALD_BLOCK) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** The emerald block of a team broken: a life of it (two in the overtime), back bare later. */
    @Override
    void breakBed(Player breaker, Team team) {
        Gamer gamer = gamers.get(breaker.getUniqueId());
        Block block = emeraldBlocks.get(team);
        if (gamer == null || phase != Phase.PLAYING || gamer.team == team || block == null) {
            return;
        }
        instance.build(block, Material.AIR, (byte) 0);
        gamer.beds++;
        plugin.lobby().recordBedBroken(modeId, gamer.id);
        int cost = overtime() ? 2 : 1;
        broadcast(ChatColor.WHITE + "" + ChatColor.BOLD + "EMERALD BLOCK > " + team.color.coloured() + ChatColor.GRAY
                + "'s was broken by " + gamer.coloured() + ChatColor.GRAY + "! Back in " + rush.blockBack + "s.", null);
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.playSound(player.getLocation(), Sound.ENDERDRAGON_GROWL, 1f, 1f);
                player.sendTitle(ChatColor.RED + "" + ChatColor.BOLD + "EMERALD BLOCK BROKEN!",
                        ChatColor.WHITE + "-" + cost + (cost > 1 ? " lives" : " life") + ", it comes back bare");
            }
        }
        lose(team, cost, ChatColor.GRAY + "Your emerald block was broken");
        later(rush.blockBack * 20L, () -> blockBack(team));
    }

    /** The emerald block comes back where it was, with no defence: the team builds it again. */
    private void blockBack(Team team) {
        Block block = emeraldBlocks.get(team);
        if (phase != Phase.PLAYING || block == null) {
            return;
        }
        if (instance.isPlaced(block)) {
            instance.restore(block);
        }
        instance.build(block, Material.EMERALD_BLOCK, (byte) 0);
        for (UUID member : team.members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null && host.gameOf(member) == this) {
                player.sendMessage(ChatColor.GREEN + "Your emerald block is back: defend it again!");
                player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.5f);
            }
        }
    }

    // --- The shop, in lives -----------------------------------------------------------------------

    /** The price of an item in lives. */
    int livesPrice(ShopItem item) {
        Integer price = rush.shop.get(item.id());
        return price == null ? 1 : price;
    }

    @Override
    String priceText(ShopItem item) {
        int price = livesPrice(item);
        return ChatColor.RED + "" + price + (price == 1 ? " life" : " lives");
    }

    @Override
    boolean affords(Player player, Gamer gamer, ShopItem item) {
        return lives.get(gamer.team) >= livesPrice(item);
    }

    @Override
    boolean pay(Player player, Gamer gamer, ShopItem item) {
        int price = livesPrice(item);
        if (lives.get(gamer.team) < price) {
            player.sendMessage(ChatColor.RED + "Your team doesn't have enough lives! Need "
                    + (price - lives.get(gamer.team)) + " more!");
            player.playSound(player.getLocation(), Sound.VILLAGER_NO, 1f, 1f);
            return false;
        }
        if (price > 0) {
            lose(gamer.team, price, gamer.coloured() + ChatColor.GRAY + " bought " + item.name());
        }
        return true;
    }

    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        if (overtime()) {
            return "Overtime: the shop is closed.";
        }
        return super.cannotBuy(gamer, item);
    }

    private boolean overtime() {
        return seconds >= rush.overtime;
    }

    // --- Every second -----------------------------------------------------------------------------

    @Override
    void events() {
        if (seconds == rush.overtime) {
            broadcast(ChatColor.RED + "" + ChatColor.BOLD + "OVERTIME! " + ChatColor.GRAY
                    + "The shops are closed; an emerald block broken costs 2 lives.", Sound.ENDERDRAGON_GROWL);
        }
        if (seconds >= rush.end) {
            Team leader = RoundsBedFightGame.leader(lives);
            broadcast(ChatColor.YELLOW + "Time is up: " + (leader == null ? "as many lives, nobody wins."
                    : leader.color.coloured() + ChatColor.YELLOW + " has the most lives!"), null);
            end(leader);
        }
    }

    /** The emeralds brought back become lives; who carries some is seen from afar. */
    @Override
    void everySecond() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer) || gamer.eliminated || gamer.respawning
                    || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            int carried = count(player, ShopItem.Currency.EMERALD);
            if (carried == 0) {
                continue;
            }
            Block block = emeraldBlocks.get(gamer.team);
            if (block != null && near(player.getLocation(), block)) {
                deposit(player, gamer, carried);
            } else {
                Location above = player.getLocation().add(0, 2.4, 0);
                player.getWorld().playEffect(above, Effect.HAPPY_VILLAGER, 0);
                player.getWorld().playEffect(above.add(0, 0.3, 0), Effect.HAPPY_VILLAGER, 0);
            }
        }
    }

    private static boolean near(Location location, Block block) {
        double dx = location.getX() - (block.getX() + 0.5);
        double dz = location.getZ() - (block.getZ() + 0.5);
        double dy = location.getY() - block.getY();
        return dx * dx + dz * dz <= DEPOSIT * DEPOSIT && dy > -2 && dy < 4;
    }

    private void deposit(Player player, Gamer gamer, int carried) {
        player.getInventory().remove(Material.EMERALD);
        player.updateInventory();
        Team team = gamer.team;
        int[] made = livesFor(stash.get(team), carried, rush.emeraldsPerLife);
        stash.put(team, made[1]);
        if (made[0] > 0) {
            lives.merge(team, made[0], Integer::sum);
            team.bed = true;
        }
        String what = gamer.coloured() + ChatColor.GREEN + " brought back " + carried + " emerald" + (carried > 1 ? "s" : "")
                + (made[0] > 0 ? ": +" + made[0] + (made[0] > 1 ? " lives" : " life") : "") + ChatColor.GRAY + " ("
                + lives.get(team) + " lives)";
        for (UUID member : team.members) {
            Player mate = Bukkit.getPlayer(member);
            if (mate != null && host.gameOf(member) == this) {
                mate.sendMessage(what);
            }
        }
        player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1.2f);
        sidebars();
    }

    // --- The sidebar ------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(phase == Phase.STARTING ? ChatColor.WHITE + "Starting..."
                : !overtime() ? ChatColor.WHITE + "Overtime in " + ChatColor.GREEN + clock(rush.overtime - seconds)
                : ChatColor.RED + "Overtime " + ChatColor.WHITE + "ends in " + ChatColor.GREEN
                        + clock(Math.max(0, rush.end - seconds)));
        lines.add("");
        for (Team team : teams) {
            int alive = 0;
            for (UUID member : team.members) {
                if (!gamers.get(member).eliminated) {
                    alive++;
                }
            }
            Block block = emeraldBlocks.get(team);
            boolean standing = block != null && block.getType() == Material.EMERALD_BLOCK;
            lines.add(team.color.letter() + " " + ChatColor.WHITE + team.color.displayName() + ": "
                    + (alive == 0 ? ChatColor.RED + "out" : ChatColor.RED + "" + lives.get(team) + "❤"
                    + (standing ? ChatColor.GREEN + " ■" : ChatColor.GRAY + " □"))
                    + (team == viewer.team ? ChatColor.GRAY + " YOU" : ""));
        }
        lines.add(" ");
        Player player = Bukkit.getPlayer(viewer.id);
        int carried = player == null ? 0 : count(player, ShopItem.Currency.EMERALD);
        lines.add(ChatColor.WHITE + "Carrying: " + ChatColor.GREEN + carried + " emerald" + (carried == 1 ? "" : "s"));
        lines.add(ChatColor.WHITE + "Next life: " + ChatColor.GREEN + stash.get(viewer.team) + "/" + rush.emeraldsPerLife);
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured()
                + ChatColor.GREEN + " team, with " + rush.startLives + " lives.");
        player.sendMessage(ChatColor.YELLOW + "Take the emeralds of the Quarry, in the middle, and of the Geodes (yours is on"
                + " the right of your camp), bring them back next to your emerald block: " + rush.emeraldsPerLife
                + " for a life. A death costs a life, your emerald block broken too. The shop is paid in lives.");
        player.sendMessage(ChatColor.GRAY + "With no life left, your next death is final. Overtime at "
                + clock(rush.overtime) + ": no more shop, a block broken costs 2 lives. /spawn takes you back to the lobby.");
    }
}
