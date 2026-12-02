package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Eco Rounds (Abel, 2/12: Bed Fight Economy, « pas mal mais faudrait revoir », reworked), 1v1 or
 * 2v2: Bed Fight in rounds ({@link RoundsBedFightGame}) with the kit of Bed Wars (a wooden sword,
 * leather armour, nothing else). Before each round the shop is open for eco-rounds.secondes-achat
 * seconds, everyone still on their spawn, with the shop of a first rush of Ranked Bed Wars
 * (eco-rounds.boutique) at its prices; each player pays with their bank (iron, gold, emeralds),
 * filled by each round played, a round won, a kill, a bed broken, and a bonus for each round their
 * team lost in a row (to come back). Who survives a round keeps what they did not use, their
 * armour and tools too; who was out of it starts again from the kit. A real choice at each round:
 * buy everything now, or keep for the next one. The first team to eco-rounds.manches-pour-gagner
 * rounds wins. In the Fixed Budget, everyone has the same budget at each round and keeps nothing:
 * only the choice of what to buy counts. Main thread only.
 */
final class EcoRoundsGame extends RoundsBedFightGame {

    /** The coins of a bank, in this order. */
    static final ShopItem.Currency[] COINS = {ShopItem.Currency.IRON, ShopItem.Currency.GOLD, ShopItem.Currency.EMERALD};

    /** After a round: its winner. */
    static final int WON = 1;
    /** After a round: nobody won it. */
    static final int NOBODY = 0;
    /** After a round: another team won it. */
    static final int LOST = -1;

    private final boolean fixed;
    private final BedwarsSettings.EcoRules eco;
    /** The bank of each player, {iron, gold, emeralds}: out of the inventory, but while the shop is open. */
    private final Map<UUID, int[]> banks = new HashMap<>();
    /** The rounds each team lost in a row. */
    private final Map<Team, Integer> lostInARow = new LinkedHashMap<>();
    /** What each player who survived the last round still had: theirs again in the next one. */
    private final Map<UUID, ItemStack[]> kept = new HashMap<>();
    /** The shop is open, before a round. */
    private boolean buying;
    private int buyLeft;
    private BukkitTask buyClock;
    /** What comes once the shop closes: the countdown of the round (none before the first one: the game's). */
    private Runnable afterBuying;

    EcoRoundsGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, boolean fixed) {
        super(plugin, host, instance, modeId, modeName, sides, plugin.catalog().only(plugin.settings().eco().shop));
        this.fixed = fixed;
        this.eco = plugin.settings().eco();
        for (Team team : teams) {
            lostInARow.put(team, 0);
        }
        for (Gamer gamer : gamers.values()) {
            banks.put(gamer.id, (fixed ? eco.fixed : eco.start).clone());
        }
    }

    @Override
    int bedsGoneSeconds() {
        return eco.rounds.bedsGone;
    }

    @Override
    int roundEndSeconds() {
        return eco.rounds.end;
    }

    @Override
    int maxRounds() {
        return eco.rounds.max;
    }

    // --- The first round: the shop during the countdown of the game -------------------------------

    /** The shop, then the usual countdown. */
    @Override
    int countdownSeconds() {
        return eco.buySeconds + ROUND_COUNTDOWN;
    }

    /** The shop half a second after the players come in the map: a client coming from another world closes what is open. */
    @Override
    void begin() {
        super.begin();
        later(10L, () -> openShop(null));
    }

    // --- The rounds -------------------------------------------------------------------------------

    /**
     * The first team to its rounds wins; else the survivors keep what they have, the others start
     * again from the kit, and everyone is paid for the round.
     */
    @Override
    Team afterRound(Team winner) {
        if (winner != null && wins.get(winner) >= eco.toWin) {
            broadcast(winner.color.coloured() + ChatColor.GOLD + " won " + eco.toWin + " rounds: they win the game!", null);
            return winner;
        }
        keepWhatSurvived();
        if (fixed) {
            return null;
        }
        for (Team team : teams) {
            if (winner == team) {
                lostInARow.put(team, 0);
            } else if (winner != null) {
                lostInARow.merge(team, 1, Integer::sum);
            }
        }
        for (Gamer gamer : gamers.values()) {
            if (!present(gamer)) {
                continue;
            }
            int outcome = winner == null ? NOBODY : gamer.team == winner ? WON : LOST;
            int[] got = income(eco, outcome, lostInARow.get(gamer.team));
            add(bank(gamer), got, 1);
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                player.sendMessage(ChatColor.GREEN + "+" + describe(got) + ChatColor.GRAY + (outcome == WON ? " (round won)"
                        : outcome == LOST ? " (round lost, " + Math.min(lostInARow.get(gamer.team), eco.lossStreak) + "x the bonus)"
                        : " (round)"));
            }
        }
        return null;
    }

    /**
     * Who is still in the round keeps their items, armour and tools; who is out of it loses them;
     * who waits for a new life (their bed still up) comes back with the kit, as in Bed Wars. In
     * the Fixed Budget, everyone starts again from the kit.
     */
    private void keepWhatSurvived() {
        kept.clear();
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (fixed || gamer.eliminated) {
                gamer.armor = 0;
                gamer.pickaxe = -1;
                gamer.axe = -1;
                gamer.shears = false;
                continue;
            }
            if (!gamer.respawning) {
                kept.put(gamer.id, copy(player.getInventory().getContents()));
            }
        }
    }

    /** Each round of the Fixed Budget: the same budget for everyone. Then the shop. */
    @Override
    void betweenRounds(Runnable next) {
        if (fixed) {
            for (Gamer gamer : gamers.values()) {
                banks.put(gamer.id, eco.fixed.clone());
            }
        }
        openShop(next);
    }

    /** What a player gets after a round: the round, and the win or the bonus of the rounds lost in a row. */
    static int[] income(BedwarsSettings.EcoRules eco, int outcome, int lostInARow) {
        int[] got = eco.perRound.clone();
        if (outcome == WON) {
            add(got, eco.win, 1);
        } else if (outcome == LOST) {
            add(got, eco.loss, Math.min(Math.max(lostInARow, 1), eco.lossStreak));
        }
        return got;
    }

    /** A kill pays its author. */
    @Override
    void died(Gamer victim, Gamer author, boolean finalKill) {
        super.died(victim, author, finalKill);
        if (author != null && author != victim && phase == Phase.PLAYING) {
            earn(author, eco.kill, "kill");
        }
    }

    /** A bed broken pays who broke it. */
    @Override
    void breakBed(Player breaker, Team team) {
        boolean was = team.bed;
        super.breakBed(breaker, team);
        Gamer gamer = gamers.get(breaker.getUniqueId());
        if (was && !team.bed && gamer != null) {
            earn(gamer, eco.bed, "bed");
        }
    }

    /** Into the player's bank, told to them (nothing in the Fixed Budget). */
    private void earn(Gamer gamer, int[] coins, String why) {
        if (fixed || empty(coins)) {
            return;
        }
        add(bank(gamer), coins, 1);
        Player player = Bukkit.getPlayer(gamer.id);
        if (player != null) {
            player.sendMessage(ChatColor.GREEN + "+" + describe(coins) + ChatColor.GRAY + " (" + why + ")");
        }
        sidebars();
    }

    // --- The shop ---------------------------------------------------------------------------------

    /** The bank in the inventory, the shop open on each player, then the shop closed in a few seconds. */
    private void openShop(Runnable next) {
        if (phase == Phase.ENDED || over) {
            return;
        }
        afterBuying = next;
        buying = true;
        buyLeft = eco.buySeconds;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            int[] bank = bank(gamer);
            int[] before = bank.clone();
            fill(player, bank);
            ShopMenu.open(player, this, null);
            player.setLevel(buyLeft);
            player.sendMessage(ChatColor.YELLOW + "The shop is open for " + buyLeft + " seconds: " + ChatColor.WHITE
                    + describe(before) + ChatColor.YELLOW + " to spend" + (fixed ? "." : ", or to keep for the next rounds."));
            player.sendMessage(ChatColor.GRAY + "Closed it? Right click to open it again.");
        }
        sidebars();
        cancel(buyClock);
        buyClock = repeat(20L, 20L, () -> {
            if (phase == Phase.ENDED || over) {
                cancel(buyClock);
                buying = false;
                return;
            }
            buyLeft--;
            for (Gamer gamer : gamers.values()) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null && present(gamer)) {
                    player.setLevel(Math.max(buyLeft, 0));
                }
            }
            if (buyLeft <= 0) {
                closeShop();
                return;
            }
            if (buyLeft <= 3 && afterBuying != null) {
                broadcast(ChatColor.YELLOW + "The shop closes in " + ChatColor.RED + buyLeft + ChatColor.YELLOW + "...",
                        Sound.NOTE_STICKS);
            }
            sidebars();
        });
    }

    /** The shop closed: what is left of the coins back in the banks, then the round. */
    private void closeShop() {
        cancel(buyClock);
        buyClock = null;
        buying = false;
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player == null || !present(gamer)) {
                continue;
            }
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof ShopMenu.Holder) {
                player.closeInventory();
            }
            int[] bank = bank(gamer);
            collect(player, bank);
            player.setLevel(0);
            if (!fixed) {
                player.sendMessage(ChatColor.GRAY + "Shop closed. In your bank: " + ChatColor.WHITE + describe(bank));
            }
        }
        sidebars();
        Runnable next = afterBuying;
        afterBuying = null;
        if (next != null) {
            next.run();
        }
    }

    /** The coins of the bank into the inventory; what has no room stays in the bank. */
    private static void fill(Player player, int[] bank) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < COINS.length; i++) {
            if (bank[i] <= 0) {
                continue;
            }
            int left = 0;
            for (ItemStack rest : inventory.addItem(new ItemStack(COINS[i].material(), bank[i])).values()) {
                left += rest.getAmount();
            }
            bank[i] = left;
        }
        player.updateInventory();
    }

    /** The coins of the inventory back into the bank. */
    private static void collect(Player player, int[] bank) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < COINS.length; i++) {
            bank[i] += BedwarsGame.count(player, COINS[i]);
            inventory.remove(COINS[i].material());
        }
        player.updateInventory();
    }

    /** A right click while the shop is open: the shop again. */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (!buying || gamer == null || !present(gamer)) {
            return false;
        }
        ShopMenu.open(player, this, null);
        return true;
    }

    @Override
    String cannotBuy(Gamer gamer, ShopItem item) {
        if (!buying) {
            return "The shop opens before each round.";
        }
        return super.cannotBuy(gamer, item);
    }

    private int[] bank(Gamer gamer) {
        return banks.computeIfAbsent(gamer.id, id -> new int[COINS.length]);
    }

    // --- The kit ----------------------------------------------------------------------------------

    /**
     * Placed for a round: what the player kept of the last one, else the kit of Bed Wars with their
     * armour and tools. After a death in a round: the kit of Bed Wars.
     */
    @Override
    void giveKit(Player player, Gamer gamer) {
        ItemStack[] saved = phase == Phase.STARTING ? kept.remove(gamer.id) : null;
        if (saved == null) {
            bedwarsKit(player, gamer);
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        wearArmor(player, gamer);
        inventory.setContents(saved);
        player.updateInventory();
    }

    private static ItemStack[] copy(ItemStack[] contents) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int slot = 0; slot < contents.length; slot++) {
            copy[slot] = contents[slot] == null ? null : contents[slot].clone();
        }
        return copy;
    }

    // --- Coins ------------------------------------------------------------------------------------

    /** to += coins, times times. */
    static void add(int[] to, int[] coins, int times) {
        for (int i = 0; i < to.length && i < coins.length; i++) {
            to[i] += coins[i] * times;
        }
    }

    static boolean empty(int[] coins) {
        for (int coin : coins) {
            if (coin != 0) {
                return false;
            }
        }
        return true;
    }

    /** "24 Iron, 3 Gold, 1 Emerald" (none: "nothing"). */
    static String describe(int[] coins) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < COINS.length && i < coins.length; i++) {
            if (coins[i] > 0) {
                parts.add(COINS[i].amount(coins[i]));
            }
        }
        return parts.isEmpty() ? "nothing" : String.join(ChatColor.GRAY + ", ", parts);
    }

    /** The bank in a line of the sidebar: "32 iron 4 gold 1 em", in their colours. */
    static String shortCoins(int[] coins) {
        String[] names = {"iron", "gold", "em"};
        ChatColor[] colours = {ChatColor.WHITE, ChatColor.GOLD, ChatColor.DARK_GREEN};
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < names.length && i < coins.length; i++) {
            if (coins[i] > 0 || i == 0) {
                parts.add(colours[i] + "" + coins[i] + " " + names[i]);
            }
        }
        return String.join(" ", parts);
    }

    // --- The sidebar ------------------------------------------------------------------------------

    @Override
    List<String> lines(Gamer viewer) {
        List<String> lines = super.lines(viewer);
        if (buying && !lines.isEmpty()) {
            lines.set(0, ChatColor.WHITE + "Shop closes in " + ChatColor.GREEN + clock(Math.max(buyLeft, 0)));
        }
        return lines;
    }

    /** The rounds won, and the player's bank (with the coins in their inventory while the shop is open). */
    @Override
    List<String> roundLines(Gamer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.WHITE + "Wins: " + score() + ChatColor.GRAY + " (first to " + eco.toWin + ")");
        int[] coins = bank(viewer).clone();
        Player player = Bukkit.getPlayer(viewer.id);
        if (buying && player != null && present(viewer)) {
            for (int i = 0; i < COINS.length; i++) {
                coins[i] += BedwarsGame.count(player, COINS[i]);
            }
        }
        lines.add(ChatColor.WHITE + "Bank: " + shortCoins(coins));
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": Bed Fight in rounds with the kit of Bed Wars, you are in the "
                + gamer.team.color.coloured() + ChatColor.GREEN + " team.");
        player.sendMessage(ChatColor.YELLOW + (fixed
                ? "Before each round, " + eco.buySeconds + " seconds in the shop with the same budget for everyone ("
                        + describe(eco.fixed) + ChatColor.YELLOW + "); nothing is kept: only what you buy counts."
                : "Before each round, " + eco.buySeconds + " seconds in the shop with your bank: rounds, rounds won, kills,"
                        + " beds and rounds lost fill it. Survive a round and you keep what you did not use."));
        player.sendMessage(ChatColor.GRAY + "First to " + eco.toWin + " rounds wins. Sudden death at "
                + clock(bedsGoneSeconds()) + " in a round, no winner at " + clock(roundEndSeconds()) + "; " + maxRounds()
                + " rounds at most. /spawn takes you back to the lobby.");
    }
}
