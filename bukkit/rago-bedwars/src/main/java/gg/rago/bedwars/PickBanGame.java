package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * Pick &amp; Ban Bed Fight (the vault's list of modes, item 7), 1v1 or 2v2: Bed Fight, after a
 * draft of the new items, the Ender Pearl, the Fireball and TNT ({@link PickBanItem}). Before the
 * countdown, the players stay on their spawn and the draft goes ({@link PickBanDraft}): side A drawn
 * at random, the bans one each in turn (A, B, A, B), then the picks in a snake (A, B, B, A, A, B), a
 * menu ({@link PickBanMenu}) for each player with a clock: pick-ban.secondes-tour seconds a turn, and
 * when they run out the item a teammate suggested, else one drawn (a side that let
 * pick-ban.tours-manques turns run out in a row has pick-ban.secondes-absent seconds a turn after). A
 * ban or a pick takes the item away from both sides: the picks are exclusive, so each side knows what
 * the other has, and the last pick is a counter. In 2v2 the players of a side choose in turn (its
 * first turn the first one, its second the other...); the other's clicks are suggestions their
 * teammate sees in the menu and that a turn run out takes; the team chat to talk. Then a short
 * countdown to read the picks (the sidebar shows them all the game), and Bed Fight as it is, the picks
 * on top of the kit at each life, as many as pick-ban.quantites gives (the Bed Lock while the bed
 * stands). The games of the queues count in {@link PickBanStats}. Main thread only.
 */
final class PickBanGame extends BedFightGame {

    /** The countdown once the draft is done: the time to read the picks. */
    static final int AFTER_DRAFT_SECONDS = 5;
    /** After the countdown starts, when the menus of the draft open (the players are in the map). */
    static final long MENU_DELAY_TICKS = 10L;
    /** The first turn has this many seconds more: the menus open a moment after it starts. */
    static final int FIRST_TURN_EXTRA = 1;
    /** The clock ticks for the side whose turn it is in its last seconds. */
    static final int TICKING_SECONDS = 3;
    /** The item that opens the draft again, while it goes. */
    static final Material DRAFT_ITEM = Material.NETHER_STAR;
    static final String DRAFT_ITEM_NAME = ChatColor.GREEN + "Pick & Ban " + ChatColor.GRAY + "(right click)";

    final BedwarsSettings.PickBanRules pickBan;
    /** The teams in the order of the draft: side A first. Set when the draft starts. */
    final List<Team> sides = new ArrayList<>();
    PickBanDraft draft;
    /** Who chooses for their side now; null when nobody can. */
    UUID chooser;
    /** The seconds left in the turn now. */
    int turnLeft;
    /** The turns each side let run out in a row. */
    private int[] missed = new int[0];
    /** The suggestions of the turn now, by player, the last one last. */
    final Map<UUID, PickBanItem> suggestions = new LinkedHashMap<>();
    private BukkitTask draftTask;
    /** True once the fight started: a game ended before it counts in no stats. */
    private boolean fought;
    private boolean counted;
    /** Started with /forcestart: its teams may be uneven, so it counts in no stats. */
    private boolean forced;
    /**
     * Where each player had each of the new items at their last death: the Wind Charge and the Smoke
     * Bomb are both fire charges, which the layout of Bed Fight (by material) cannot tell apart.
     */
    private final Map<UUID, Map<GameItem, Integer>> specialSlots = new HashMap<>();

    PickBanGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides) {
        // as they come: a party forced alone is one team, never a 1v2
        super(plugin, host, instance, modeId, modeName, sides, true);
        this.pickBan = settings.pickBan();
    }

    // --- The draft ----------------------------------------------------------------------------------

    /** The countdown once the draft is done (the draft holds it until then). */
    @Override
    int countdownSeconds() {
        return AFTER_DRAFT_SECONDS;
    }

    /** Every client is at its start: the draft starts, its menus open a moment later. */
    @Override
    void countdownStarts() {
        if (draft != null || teams.isEmpty()) {
            return;
        }
        List<Team> order = new ArrayList<>(teams);
        Collections.shuffle(order, ThreadLocalRandom.current());
        sides.addAll(order.subList(0, Math.min(2, order.size())));
        draft = new PickBanDraft(pickBan.pool, sides.size(), pickBan.bans, pickBan.picks);
        missed = new int[sides.size()];
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "The draft starts! " + ChatColor.YELLOW
                + (sides.size() > 1 ? sides.get(0).color.coloured() + ChatColor.YELLOW + " bans first, "
                        + sides.get(1).color.coloured() + ChatColor.YELLOW + " has the last pick." : "Your bans, then your picks."),
                Sound.NOTE_PLING);
        title(ChatColor.GOLD + "" + ChatColor.BOLD + "PICK & BAN", ChatColor.WHITE + "Ban " + pickBan.bans + ", then pick "
                + pickBan.picks + ", in turn");
        nextTurn(FIRST_TURN_EXTRA);
        later(MENU_DELAY_TICKS, this::openMenus);
        draftTask = repeat(20L, 20L, this::draftSecond);
    }

    /** The countdown waits while the draft goes. */
    @Override
    boolean holdsCountdown() {
        return draft == null || !draft.isDone();
    }

    /** True while the draft goes. */
    boolean drafting() {
        return phase == Phase.STARTING && draft != null && !draft.isDone();
    }

    /** The side of this team in the draft (0 is side A), or -1. */
    int sideOf(Team team) {
        return sides.indexOf(team);
    }

    /** The players of this side who may still choose: in the game, not gone. */
    List<Gamer> choosers(int side) {
        List<Gamer> here = new ArrayList<>();
        if (side < 0 || side >= sides.size()) {
            return here;
        }
        for (UUID member : sides.get(side).members) {
            Gamer gamer = gamers.get(member);
            if (gamer != null && !gamer.eliminated && present(gamer)) {
                here.add(gamer);
            }
        }
        return here;
    }

    /** Who chooses for a turn: the players of its side in turn, its first turn the first one. */
    static <T> T chooserOf(List<T> players, PickBanDraft.Step step) {
        return players.isEmpty() ? null : players.get(step.ofSide % players.size());
    }

    /** The next turn: its chooser told, its clock set (shorter for a side that let turns run out). */
    private void nextTurn(int extra) {
        PickBanDraft.Step step = draft.current();
        if (step == null) {
            return;
        }
        Gamer next = chooserOf(choosers(step.side), step);
        chooser = next == null ? null : next.id;
        turnLeft = turnSeconds(step.side) + extra;
        suggestions.clear();
        Player player = next == null ? null : Bukkit.getPlayer(next.id);
        if (player != null) {
            player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.4f);
            if (PickBanMenu.openOf(player, this) == null && extra == 0) {
                player.sendMessage(ChatColor.YELLOW + "Your turn to " + verb(step) + ChatColor.GRAY
                        + ": right click to open the draft (" + turnLeft + " s).");
            }
        }
        refreshMenus();
        sidebars();
    }

    /** The seconds of a turn of this side. */
    int turnSeconds(int side) {
        return missed[side] >= pickBan.missedTurns ? pickBan.awaySeconds : pickBan.turnSeconds;
    }

    private static String verb(PickBanDraft.Step step) {
        return step.ban ? "ban" : "pick";
    }

    /** Each second of the draft: the clock; out of time, the turn takes a suggestion or a drawn item. */
    private void draftSecond() {
        if (!drafting()) {
            cancel(draftTask);
            draftTask = null;
            return;
        }
        turnLeft--;
        PickBanDraft.Step step = draft.current();
        if (turnLeft <= 0) {
            missed[step.side]++;
            PickBanItem item = draft.fallback(suggestionOf(step.side), ThreadLocalRandom.current());
            choose(step.side, item, null);
            if (missed[step.side] == pickBan.missedTurns && !draft.isDone()) {
                tellSide(step.side, ChatColor.RED + "Your side let " + pickBan.missedTurns + " turns run out: your turns last "
                        + pickBan.awaySeconds + " s now, until you choose one in time.");
            }
            return;
        }
        if (turnLeft <= TICKING_SECONDS) {
            for (Gamer gamer : choosers(step.side)) {
                Player player = Bukkit.getPlayer(gamer.id);
                if (player != null) {
                    player.playSound(player.getLocation(), Sound.NOTE_STICKS, 1f, 1f);
                }
            }
        }
        refreshMenus();
    }

    /** The last suggestion a player of this side made for the turn now, or null. */
    PickBanItem suggestionOf(int side) {
        PickBanItem last = null;
        for (Map.Entry<UUID, PickBanItem> suggestion : suggestions.entrySet()) {
            Gamer gamer = gamers.get(suggestion.getKey());
            if (gamer != null && sideOf(gamer.team) == side) {
                last = suggestion.getValue();
            }
        }
        return last;
    }

    /**
     * A click on an item of the menu: the chooser bans or picks it; a teammate suggests it; the other
     * side is told to wait.
     */
    void clicked(Player player, PickBanItem item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer == null || draft == null || phase != Phase.STARTING || !present(gamer)) {
            return;
        }
        if (draft.isDone()) {
            refuse(player, "The draft is over: the fight is next.");
            return;
        }
        int side = sideOf(gamer.team);
        PickBanDraft.Step step = draft.current();
        if (side < 0) {
            refuse(player, "Your team is not in this draft.");
            return;
        }
        if (step.side != side) {
            refuse(player, "Wait: " + sides.get(step.side).color.coloured() + ChatColor.RED + " is to " + verb(step) + ".");
            return;
        }
        String refused = draft.refused(side, item);
        if (refused != null) {
            refuse(player, refused);
            return;
        }
        if (gamer.id.equals(chooser) || chooser == null) {
            missed[side] = 0;
            choose(side, item, gamer);
            return;
        }
        if (suggestions.get(gamer.id) == item) {
            return;
        }
        // a teammate's turn: a suggestion, which the chooser sees and a turn run out takes
        suggestions.remove(gamer.id);
        suggestions.put(gamer.id, item);
        Gamer by = gamers.get(chooser);
        tellSide(side, ChatColor.LIGHT_PURPLE + gamer.name + " suggests to " + verb(step) + " " + item.coloured()
                + ChatColor.LIGHT_PURPLE + (by != null ? " (" + by.name + " chooses)" : "") + ".");
        Player them = Bukkit.getPlayer(chooser);
        if (them != null) {
            them.playSound(them.getLocation(), Sound.NOTE_PLING, 1f, 2f);
        }
        player.playSound(player.getLocation(), Sound.CLICK, 1f, 1f);
        refreshMenus();
    }

    private static void refuse(Player player, String why) {
        player.sendMessage(ChatColor.RED + why);
        player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 1f);
    }

    /** The side takes this item for its turn: everyone told; by null, the turn ran out. */
    private void choose(int side, PickBanItem item, Gamer by) {
        PickBanDraft.Step step = draft.choose(side, item);
        String team = sides.get(side).color.coloured();
        String how = by == null ? ChatColor.GRAY + " (out of time)" : teamSize() > 1 ? ChatColor.GRAY + " (" + by.name + ")" : "";
        broadcast(team + ChatColor.YELLOW + (step.ban ? " banned " : " picked ") + item.coloured() + how,
                by == null ? Sound.NOTE_BASS : step.ban ? Sound.ITEM_BREAK : Sound.ORB_PICKUP);
        if (draft.isDone()) {
            draftDone();
        } else {
            nextTurn(0);
        }
    }

    /**
     * The draft is done: each side's picks and bans told, the picks in everyone's kit at once (seen
     * under the menu), and the countdown goes on.
     */
    private void draftDone() {
        cancel(draftTask);
        draftTask = null;
        chooser = null;
        suggestions.clear();
        broadcast(ChatColor.GOLD + "" + ChatColor.BOLD + "The draft is done!", Sound.LEVEL_UP);
        for (int side = 0; side < sides.size(); side++) {
            String team = sides.get(side).color.coloured();
            broadcast(team + ChatColor.GRAY + " picks: " + ChatColor.WHITE + PickBanItem.labels(draft.picks(side))
                    + ChatColor.DARK_GRAY + " - bans: " + PickBanItem.labels(draft.bans(side)), null);
        }
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated) {
                giveKit(player, gamer);
            }
        }
        refreshMenus();
        sidebars();
    }

    /** The game is on: the menus close. */
    @Override
    void started() {
        super.started();
        fought = true;
        closeMenus();
        sidebars();
    }

    /** A player gone in the middle of the draft: their turn goes to a teammate, their suggestion away. */
    @Override
    void left(Gamer gamer) {
        super.left(gamer);
        if (!drafting()) {
            return;
        }
        suggestions.remove(gamer.id);
        PickBanDraft.Step step = draft.current();
        if (gamer.id.equals(chooser)) {
            Gamer next = chooserOf(choosers(step.side), step);
            chooser = next == null ? null : next.id;
            turnLeft = Math.max(turnLeft, turnSeconds(step.side));
            if (next != null) {
                tellSide(step.side, ChatColor.YELLOW + gamer.name + " left: " + next.name + " chooses this "
                        + verb(step) + ".");
                Player player = Bukkit.getPlayer(next.id);
                if (player != null) {
                    player.playSound(player.getLocation(), Sound.NOTE_PLING, 1f, 1.4f);
                }
            }
        }
        refreshMenus();
    }

    private void tellSide(int side, String message) {
        for (Gamer gamer : choosers(side)) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null) {
                player.sendMessage(message);
            }
        }
    }

    // --- The menu -------------------------------------------------------------------------------------

    /** What this player sees of the draft now. */
    PickBanMenu.View viewFor(Gamer gamer) {
        PickBanMenu.View view = new PickBanMenu.View();
        view.draft = draft;
        view.rules = pickBan;
        int side = Math.max(0, sideOf(gamer.team));
        view.side = side;
        view.enemy = sides.size() > 1 ? 1 - side : -1;
        view.own = sides.get(side).color;
        view.other = view.enemy >= 0 ? sides.get(view.enemy).color : null;
        view.ownNames = names(sides.get(side));
        view.otherNames = view.enemy >= 0 ? names(sides.get(view.enemy)) : Collections.<String>emptyList();
        PickBanDraft.Step step = draft.current();
        view.chooses = step != null && step.side == side && (gamer.id.equals(chooser) || chooser == null);
        Gamer by = chooser == null ? null : gamers.get(chooser);
        view.chooser = by == null ? "your team" : by.name;
        view.secondsLeft = Math.max(0, turnLeft);
        Map<PickBanItem, String> shown = new EnumMap<>(PickBanItem.class);
        if (step != null && step.side == side) {
            for (Map.Entry<UUID, PickBanItem> suggestion : suggestions.entrySet()) {
                Gamer from = gamers.get(suggestion.getKey());
                if (from != null && from != gamer && from.team == gamer.team) {
                    shown.put(suggestion.getValue(), from.name);
                }
            }
        }
        view.suggestions = shown;
        view.mine = suggestions.get(gamer.id);
        return view;
    }

    private List<String> names(Team team) {
        List<String> names = new ArrayList<>();
        for (UUID member : team.members) {
            Gamer gamer = gamers.get(member);
            if (gamer != null) {
                names.add(gamer.name + (present(gamer) && !gamer.eliminated ? "" : ChatColor.GRAY + " (left)"));
            }
        }
        return names;
    }

    /** The menu of the draft to this player, as they see it now (while it goes, and until the fight). */
    void openMenu(Player player, Gamer gamer) {
        if (draft != null && phase == Phase.STARTING && sideOf(gamer.team) >= 0) {
            PickBanMenu.open(player, this, viewFor(gamer));
        }
    }

    private void openMenus() {
        if (phase != Phase.STARTING || draft == null) {
            return;
        }
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && !gamer.eliminated) {
                openMenu(player, gamer);
            }
        }
    }

    /** Each open menu of the draft drawn again, in place. */
    void refreshMenus() {
        if (draft == null) {
            return;
        }
        for (Gamer gamer : present()) {
            Player player = Bukkit.getPlayer(gamer.id);
            PickBanMenu.Holder holder = player == null ? null : PickBanMenu.openOf(player, this);
            if (holder != null && sideOf(gamer.team) >= 0) {
                PickBanMenu.draw(holder.getInventory(), holder, viewFor(gamer));
            }
        }
    }

    private void closeMenus() {
        for (Gamer gamer : gamers.values()) {
            Player player = Bukkit.getPlayer(gamer.id);
            if (player != null && PickBanMenu.openOf(player, this) != null) {
                player.closeInventory();
            }
        }
    }

    /** A right click before the fight: the menu of the draft (no pearl, no item thrown before the start). */
    @Override
    boolean use(Player player, ItemStack item) {
        Gamer gamer = gamers.get(player.getUniqueId());
        if (gamer != null && phase == Phase.STARTING && draft != null) {
            openMenu(player, gamer);
            return true;
        }
        return super.use(player, item);
    }

    // --- The kit ----------------------------------------------------------------------------------------

    /**
     * The kit of Bed Fight; during the draft, the item that opens its menu; after it, the side's
     * picks, as many of each as pick-ban.quantites gives (the Bed Lock while the bed stands).
     */
    @Override
    ItemStack[] kitOfLife(ItemStack[] contents, Gamer gamer) {
        ItemStack[] kit = super.kitOfLife(contents, gamer);
        int side = sideOf(gamer.team);
        if (draft == null || !draft.isDone() || side < 0) {
            return phase == Phase.STARTING ? RbwRole.withExtras(kit, Collections.singletonList(draftItem())) : kit;
        }
        List<ItemStack> extras = new ArrayList<>();
        for (PickBanItem item : draft.picks(side)) {
            extras.addAll(itemsOf(item, pickBan.amount(item), gamer));
        }
        return RbwRole.withExtras(kit, extras);
    }

    /** The items of a pick for a life: this many of it (Grapple Rods one by one, each with its pulls). */
    List<ItemStack> itemsOf(PickBanItem item, int amount, Gamer gamer) {
        List<ItemStack> items = new ArrayList<>();
        if (item == PickBanItem.BED_LOCK && !gamer.team.bed) {
            // nothing left to lock
            return items;
        }
        if (item.special == GameItem.GRAPPLE_ROD) {
            for (int i = 0; i < amount; i++) {
                items.add(item.special.create(1));
            }
            return items;
        }
        if (item.special != null) {
            items.add(item.special.create(amount));
            return items;
        }
        ShopItem shop = catalog.byId(item.id);
        ItemStack stack = shop != null ? stack(shop, gamer) : new ItemStack(item.icon);
        stack.setAmount(amount);
        items.add(stack);
        return items;
    }

    static ItemStack draftItem() {
        ItemStack star = new ItemStack(DRAFT_ITEM);
        ItemMeta meta = star.getItemMeta();
        meta.setDisplayName(DRAFT_ITEM_NAME);
        meta.setLore(Collections.singletonList(ChatColor.GRAY + "Opens the draft: ban, pick, see theirs."));
        star.setItemMeta(meta);
        return star;
    }

    /** Where the player had each new item, kept for the next life (with the layout of Bed Fight). */
    @Override
    void beforeDeath(Player victim, Gamer gamer) {
        super.beforeDeath(victim, gamer);
        specialSlots.put(gamer.id, slotsOf(victim.getInventory().getContents(), specialSlots.get(gamer.id)));
    }

    /**
     * The slot of each new item in these contents; one not there keeps its slot of before if no
     * item there now is a new one.
     */
    static Map<GameItem, Integer> slotsOf(ItemStack[] contents, Map<GameItem, Integer> before) {
        Map<GameItem, Integer> slots = new EnumMap<>(GameItem.class);
        for (int slot = 0; slot < contents.length; slot++) {
            GameItem special = GameItem.of(contents[slot]);
            if (special != null && !slots.containsKey(special)) {
                slots.put(special, slot);
            }
        }
        if (before != null) {
            for (Map.Entry<GameItem, Integer> old : before.entrySet()) {
                if (!slots.containsKey(old.getKey()) && !slots.containsValue(old.getValue())) {
                    slots.put(old.getKey(), old.getValue());
                }
            }
        }
        return slots;
    }

    /** The kit of Bed Fight, then each new item back in its slot of the last life (a swap). */
    @Override
    void giveKit(Player player, Gamer gamer) {
        super.giveKit(player, gamer);
        Map<GameItem, Integer> slots = specialSlots.get(gamer.id);
        if (slots == null || slots.isEmpty()) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        if (putBack(contents, slots)) {
            inventory.setContents(contents);
            player.updateInventory();
        }
    }

    /** Each new item of these contents moved to its slot (swapped with what is there). True if one moved. */
    static boolean putBack(ItemStack[] contents, Map<GameItem, Integer> slots) {
        boolean moved = false;
        for (Map.Entry<GameItem, Integer> wanted : slots.entrySet()) {
            int to = wanted.getValue();
            if (to < 0 || to >= contents.length) {
                continue;
            }
            for (int from = 0; from < contents.length; from++) {
                if (from != to && GameItem.of(contents[from]) == wanted.getKey() && GameItem.of(contents[to]) != wanted.getKey()) {
                    ItemStack there = contents[to];
                    contents[to] = contents[from];
                    contents[from] = there;
                    moved = true;
                    break;
                }
            }
        }
        return moved;
    }

    // --- What the players read --------------------------------------------------------------------------

    /**
     * During the draft: whose turn, then each side's picks and bans. Then the clock and the teams of
     * Bed Fight, each side's picks, the kills.
     */
    @Override
    List<String> lines(Gamer viewer) {
        if (draft == null) {
            return super.lines(viewer);
        }
        List<String> lines = new ArrayList<>();
        if (!draft.isDone()) {
            PickBanDraft.Step step = draft.current();
            int turn = draft.stepsDone() + 1;
            lines.add(ChatColor.WHITE + "Draft: " + ChatColor.YELLOW + (step.ban ? "Ban" : "Pick") + " " + turn + "/"
                    + draft.order().size());
            Team team = sides.get(step.side);
            lines.add(ChatColor.WHITE + "Turn: " + team.color.coloured() + (team == viewer.team ? ChatColor.GRAY + " YOU" : "")
                    + ChatColor.GRAY + " (" + Math.max(0, turnLeft) + "s)");
            lines.add(ChatColor.WHITE + "Picks:");
            for (int side = 0; side < sides.size(); side++) {
                lines.add(sides.get(side).color.letter() + " " + ChatColor.WHITE + PickBanItem.shortNames(draft.picks(side)));
            }
            lines.add(ChatColor.WHITE + "Bans:");
            for (int side = 0; side < sides.size(); side++) {
                lines.add(sides.get(side).color.letter() + " " + ChatColor.GRAY + PickBanItem.shortNames(draft.bans(side)));
            }
            return lines;
        }
        List<String> base = super.lines(viewer);
        lines.addAll(base.subList(0, Math.min(base.size(), 2 + teams.size())));
        lines.add(" ");
        for (int side = 0; side < sides.size(); side++) {
            lines.add(sides.get(side).color.letter() + " " + ChatColor.WHITE + PickBanItem.shortNames(draft.picks(side)));
        }
        lines.add(ChatColor.WHITE + "Kills: " + ChatColor.GREEN + (viewer.kills + viewer.finalKills));
        return lines;
    }

    @Override
    void welcome(Player player, Gamer gamer) {
        player.sendMessage(ChatColor.GREEN + "" + ChatColor.BOLD + modeName + ChatColor.GREEN + " on " + ChatColor.WHITE
                + instance.map().world() + ChatColor.GREEN + ": you are in the " + gamer.team.color.coloured() + ChatColor.GREEN
                + " team. First the draft, in the menu: each side bans " + pickBan.bans + " items, then picks " + pickBan.picks
                + ", in turn.");
        player.sendMessage(ChatColor.GRAY + "Bans A, B, A, B, then picks A, B, B, A...: the second side has the last pick."
                + " A ban or a pick is gone for both sides: your picks are yours alone, and you see theirs.");
        player.sendMessage(ChatColor.GRAY + "Your picks come at each life with the Bed Fight kit. " + pickBan.turnSeconds
                + " s a turn: out of time, a suggestion or a drawn item. Closed the menu? Right click.");
        if (teamSize() > 1) {
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Your team chooses in turn: on your teammate's turn, click an item to"
                    + " suggest it. The chat is your team's (! for everyone).");
        }
        player.sendMessage(ChatColor.GRAY + "Then Bed Fight: break their bed, you come back while yours stands. The beds go at "
                + clock(BEDS_GONE_SECONDS) + ", a draw at " + clock(GAME_END_SECONDS) + ". /spawn takes you back to the lobby.");
    }

    /** The first killers, then each side's picks and bans. */
    @Override
    List<String> endBoard() {
        List<String> lines = super.endBoard();
        if (draft == null || !draft.isDone()) {
            return lines;
        }
        if (!lines.isEmpty()) {
            lines.add("");
        }
        for (int side = 0; side < sides.size(); side++) {
            lines.add("  " + sides.get(side).color.coloured() + ChatColor.GRAY + " picked " + ChatColor.WHITE
                    + PickBanItem.labels(draft.picks(side)) + ChatColor.DARK_GRAY + ", banned " + PickBanItem.labels(draft.bans(side)));
        }
        return lines;
    }

    /** The end: the menus close, the draft counts in the numbers of the items (a game of the queues fought). */
    @Override
    void end(Team winner) {
        closeMenus();
        if (!counted && countsInStats()) {
            counted = true;
            plugin.pickBanStats().record(modeId, draft, winner == null ? -1 : sideOf(winner));
        }
        super.end(winner);
    }

    /** /forcestart: the game plays on with the players there (its draft as it is), and counts in no stats. */
    @Override
    boolean forceStart() {
        forced = true;
        return false;
    }

    /** True if this game counts: two sides drafted, the fight on, no private (party) nor forced game. */
    boolean countsInStats() {
        if (forced || draft == null || !draft.isDone() || !fought || sides.size() < 2 || phase == Phase.ENDED) {
            return false;
        }
        for (UUID id : gamers.keySet()) {
            if (plugin.lobby().inPrivateGame(id)) {
                return false;
            }
        }
        return true;
    }
}
