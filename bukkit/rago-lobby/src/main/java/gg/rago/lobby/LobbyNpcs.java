package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

/**
 * The NPCs and leaderboards of the lobby, standing on the /lobby points named in config.yml. A
 * mode NPC is a player in its skin ({@link NpcSkins}; Steve without one) ({@link FakePlayer}, sent through PacketEvents)
 * with empty hands, facing the spawn, with its name and its queue count
 * floating above its head (two invisible armor stands). A click on it or its lines (left or
 * right) joins its mode's queue, or opens a menu of its modes when it has several or when its
 * mode is not open yet (the menu then says so). Stats NPCs and leaderboard walls are drawn by
 * {@link StatsDisplays}. Main thread only.
 */
final class LobbyNpcs implements Listener {

    /** Starts the name of every stand we spawn, so that a restart finds the old ones. */
    private static final String MARKER = ChatColor.RESET.toString() + ChatColor.RESET;
    private static final double LINE = FakeHologram.LINE;
    /** Height above the NPC's feet of its lowest line, just above its head (a player is 1.8 high). */
    static final double ABOVE_HEAD = 2.25;
    private static final long CLICK_COOLDOWN_MS = 300;
    /** Prefix of the NPC bodies' names: a colour code, so that no real player has one of them. */
    private static final String BODY_NAME = ChatColor.DARK_GRAY + "pnj";

    private final LobbySettings settings;
    private final LobbyState state;
    private final LobbyPoints points;
    private final QueueController queues;
    private final ModeMenu menu;
    private final FakeEntities fakes;
    private final StatsDisplays displays;

    /** Opens the Rago Shop (the Shop NPC), as the emerald of the hotbar does. */
    private java.util.function.Consumer<Player> shop;
    /** The signed skin of a name of skin.yml, or null for Steve. */
    private java.util.function.Function<String, Skin> skins = id -> null;
    /** The skin of a Minecraft account (skin-joueur:), or null for Steve. */
    private java.util.function.Function<String, Skin> accountSkins = name -> null;
    /** The rank of an id of rangs: (rang: of a person), or null. */
    private java.util.function.Function<String, RankDef> ranks = id -> null;

    /** Every stand we spawned, to the point it belongs to. */
    private final Map<UUID, String> stands = new HashMap<>();
    /** The line under each NPC's name, kept up to date with the queue count. */
    private final Map<String, ArmorStand> countLines = new HashMap<>();
    private final Set<Long> keptChunks = new HashSet<>();
    private final Map<UUID, Long> lastClick = new HashMap<>();

    LobbyNpcs(LobbySettings settings, LobbyState state, LobbyPoints points, QueueController queues, ModeMenu menu,
            FakeEntities fakes, StatsDisplays displays) {
        this.settings = settings;
        this.state = state;
        this.points = points;
        this.queues = queues;
        this.menu = menu;
        this.fakes = fakes;
        this.displays = displays;
    }

    void setShop(java.util.function.Consumer<Player> shop) {
        this.shop = shop;
    }

    void setSkins(java.util.function.Function<String, Skin> skins) {
        this.skins = skins;
    }

    void setAccountSkins(java.util.function.Function<String, Skin> accountSkins) {
        this.accountSkins = accountSkins;
    }

    void setRanks(java.util.function.Function<String, RankDef> ranks) {
        this.ranks = ranks;
    }

    /** What the NPC wears: the skin of its account (skin-joueur:), else of its skin:, else Steve (null). */
    private Skin skinOf(LobbyNpc npc) {
        return npc.account() != null ? accountSkins.apply(npc.account()) : skins.apply(npc.skin());
    }

    /**
     * The name above a person: after the prefix of their rank and in its colour, as above a
     * player's head ("§4[OWNER] §4qRago"); the name alone without a rank.
     */
    static String personName(String name, RankDef rank) {
        return rank == null ? name : rank.prefix() + rank.nameColour() + name;
    }

    /**
     * The name of the body of the NPC at this index of {@link LobbySettings#npcs()}: the lobby
     * scoreboard hides the name tags of these names.
     */
    static String bodyName(int index) {
        return BODY_NAME + index;
    }

    /** The name of the body of the quests NPC ({@link QuestsNpc}), hidden the same way. */
    static String questsName() {
        return BODY_NAME + "q";
    }

    /** The name of the body on this step of a podium (0 for the first place), hidden the same way. */
    static String podiumName(int place) {
        return BODY_NAME + "p" + place;
    }

    /** (Re)spawns everything, after the start or after a point moved. Returns how many stand. */
    int spawnAll() {
        removeAll();
        World world = state.world();
        int placed = 0;
        List<LobbyNpc> npcs = settings.npcs();
        for (int index = 0; index < npcs.size(); index++) {
            LobbyNpc npc = npcs.get(index);
            SpawnPoint point = points.get(npc.point());
            if (point == null) {
                continue;
            }
            Location base = point.in(world);
            // Facing the spawn, where players come from, whatever way the builder looked; with
            // regard: point, the way its point was placed (the Shop and the leaderboards look at
            // the centre of the lobby: the owner's ask of 27/11).
            Location spawn = state.spawn();
            if (!settings.facesItsPoint(npc.point())) {
                base.setYaw(yawTowards(base.getX(), base.getZ(), spawn.getX(), spawn.getZ()));
            }
            base.setPitch(0f);
            Chunk chunk = base.getChunk();
            chunk.load();
            keptChunks.add(key(chunk.getX(), chunk.getZ()));
            removeOldStands(base);
            if (npc.kind() != LobbyNpc.Kind.LEADERBOARDS) {
                base = onPedestal(base, settings.pedestal(npc.point()));
                removeOldStands(base);
            }
            if (npc.kind() == LobbyNpc.Kind.LEADERBOARDS) {
                displays.addWall(npc, base);
                List<Location> steps = steps(npc, world, spawn);
                if (!steps.isEmpty()) {
                    displays.addPodium(npc, steps);
                    SpawnPoint chooser = npc.podiumSelector() == null ? null : points.get(npc.podiumSelector());
                    if (chooser != null) {
                        displays.addPodiumSelector(npc, chooser.in(world));
                    }
                }
            } else if (npc.kind() == LobbyNpc.Kind.STATS) {
                displays.addStatsNpc(npc, bodyName(index), skinOf(npc), base);
            } else if (npc.kind() == LobbyNpc.Kind.SHOP) {
                fakes.add(new FakePlayer(base, bodyName(index), skinOf(npc),
                        (player, left) -> click(player, npc.point())));
                Location lowest = base.clone().add(0, ABOVE_HEAD - FakeHologram.NAME_HEIGHT, 0);
                label(npc, lowest.clone().add(0, LINE, 0), npc.name());
                label(npc, lowest, npc.subtitle());
            } else if (npc.kind() == LobbyNpc.Kind.PERSON) {
                // a person of the server (plan 5.6): a click does nothing
                fakes.add(new FakePlayer(base, bodyName(index), skinOf(npc), (player, left) -> { }));
                Location lowest = base.clone().add(0, ABOVE_HEAD - FakeHologram.NAME_HEIGHT, 0);
                String name = personName(npc.name(), npc.rank() == null ? null : ranks.apply(npc.rank()));
                if (npc.subtitle() != null) {
                    label(npc, lowest.clone().add(0, LINE, 0), name);
                    label(npc, lowest, npc.subtitle());
                } else {
                    label(npc, lowest, name);
                }
            } else if (npc.kind() == LobbyNpc.Kind.PRODUCT) {
                // a product of Rago (plan 5.6A): a click shows its links; its title
                // (OUR OTHER PRODUCTS) above its name, its line under it
                fakes.add(new FakePlayer(base, bodyName(index), skinOf(npc), (player, left) -> click(player, npc.point())));
                List<String> lines = new ArrayList<>();
                if (npc.title() != null) {
                    lines.add(npc.title());
                }
                lines.add(npc.name());
                if (npc.subtitle() != null) {
                    lines.add(npc.subtitle());
                }
                Location lowest = base.clone().add(0, ABOVE_HEAD - FakeHologram.NAME_HEIGHT, 0);
                for (int line = 0; line < lines.size(); line++) {
                    label(npc, lowest.clone().add(0, LINE * (lines.size() - 1 - line), 0), lines.get(line));
                }
            } else if (npc.kind() == LobbyNpc.Kind.SELECTOR) {
                // the leaderboard selector: a click opens the menu of its stats
                fakes.add(new FakePlayer(base, bodyName(index), skinOf(npc),
                        (player, left) -> click(player, npc.point())));
                Location lowest = base.clone().add(0, ABOVE_HEAD - FakeHologram.NAME_HEIGHT, 0);
                if (npc.subtitle() != null) {
                    label(npc, lowest.clone().add(0, LINE, 0), npc.name());
                    label(npc, lowest, npc.subtitle());
                } else {
                    label(npc, lowest, npc.name());
                }
            } else {
                body(npc, index, base);
                Location lowest = base.clone().add(0, ABOVE_HEAD - FakeHologram.NAME_HEIGHT, 0);
                // The name, the line under it if any (the slogan of a category), the queue.
                int above = 1;
                if (npc.subtitle() != null) {
                    label(npc, lowest.clone().add(0, LINE, 0), npc.subtitle());
                    above = 2;
                }
                label(npc, lowest.clone().add(0, LINE * above, 0), npc.name());
                countLines.put(npc.point(), label(npc, lowest, countText(npc)));
            }
            placed++;
        }
        removeStrays(world.getEntities());
        return placed;
    }

    /**
     * As on Hypixel, a figure stands one block higher than its point, on its block (polished
     * andesite, or its bloc: in config.yml) put where its feet were. The same block each start:
     * nothing piles up. When the block of its bloc: is already under the point, on its own (the
     * builder put it there, it is not a floor of that block), the figure stands on it, on its
     * point, and nothing is put.
     */
    @SuppressWarnings("deprecation") // Block#getData, Block#setTypeIdAndData: the 1.8 way to the data of a block
    static Location onPedestal(Location point, Pedestal pedestal) {
        org.bukkit.block.Block feet = point.getBlock();
        org.bukkit.block.Block under = feet.getRelative(org.bukkit.block.BlockFace.DOWN);
        if (pedestal.builtUnder(under.getType(), under.getData(), besideOfItsKind(under))) {
            Location on = point.clone();
            on.setY(Math.floor(point.getY()));
            return on;
        }
        feet.setTypeIdAndData(pedestal.material().getId(), pedestal.data(), false);
        return pedestalTop(point);
    }

    /** How many of the blocks north, south, east and west of this one are of its type and data. */
    @SuppressWarnings("deprecation") // Block#getData: the 1.8 way to the data of a block
    static int besideOfItsKind(org.bukkit.block.Block block) {
        int count = 0;
        for (org.bukkit.block.BlockFace face : new org.bukkit.block.BlockFace[] {org.bukkit.block.BlockFace.NORTH,
                org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.WEST}) {
            org.bukkit.block.Block side = block.getRelative(face);
            if (side.getType() == block.getType() && side.getData() == block.getData()) {
                count++;
            }
        }
        return count;
    }

    /** Where a figure stands on the pedestal put at its point: on top of that block. */
    static Location pedestalTop(Location point) {
        Location top = point.clone();
        top.setY(Math.floor(point.getY()) + 1.0);
        return top;
    }

    /**
     * Where the podium of a wall stands, first place first: on its points or coordinates, facing the
     * spawn. A step on a point not placed yet is left out, with the ones after it.
     */
    private List<Location> steps(LobbyNpc wall, World world, Location spawn) {
        List<Location> steps = new ArrayList<>();
        for (String step : wall.podium()) {
            double[] xyz = LobbyNpc.coordinates(step);
            Location at;
            if (xyz != null) {
                at = new Location(world, xyz[0], xyz[1], xyz[2]);
            } else {
                SpawnPoint point = points.get(step);
                if (point == null) {
                    break;
                }
                at = point.in(world);
            }
            at.setYaw(yawTowards(at.getX(), at.getZ(), spawn.getX(), spawn.getZ()));
            at.setPitch(0f);
            steps.add(at);
        }
        return steps;
    }

    /** Removes every stand we spawned (on disable, and before a respawn). */
    void removeAll() {
        for (Entity entity : state.world().getEntities()) {
            if (stands.containsKey(entity.getUniqueId())) {
                entity.remove();
            }
        }
        stands.clear();
        countLines.clear();
        keptChunks.clear();
        fakes.clear();
        displays.clearWalls();
    }

    /** Once a second: the queue counts. */
    void update() {
        for (LobbyNpc npc : settings.npcs()) {
            ArmorStand line = countLines.get(npc.point());
            if (line != null && line.isValid()) {
                String text = MARKER + countText(npc);
                if (!text.equals(line.getCustomName())) {
                    line.setCustomName(text);
                }
            }
        }
    }

    private String countText(LobbyNpc npc) {
        int waiting = 0;
        boolean playable = false;
        for (String id : npc.modeIds()) {
            if (queues.isPlayable(id)) {
                playable = true;
                waiting += queues.waiting(id);
            }
        }
        if (!playable) {
            return ChatColor.DARK_GRAY + "Coming soon";
        }
        return ChatColor.WHITE + "" + waiting + ChatColor.GRAY + " in queue " + ChatColor.DARK_GRAY + "· "
                + ChatColor.GREEN + "Click to play";
    }

    private void body(final LobbyNpc npc, int index, Location at) {
        fakes.add(new FakePlayer(at, bodyName(index), skinOf(npc), (player, left) -> click(player, npc.point())));
    }

    private ArmorStand label(LobbyNpc npc, Location at, String text) {
        ArmorStand stand = spawn(npc, at);
        stand.setVisible(false);
        stand.setSmall(true);
        stand.setCustomName(MARKER + text);
        stand.setCustomNameVisible(true);
        return stand;
    }

    private ArmorStand spawn(LobbyNpc npc, Location at) {
        ArmorStand stand = at.getWorld().spawn(at, ArmorStand.class);
        stand.setGravity(false);
        stand.setCustomName(MARKER);
        stand.setRemoveWhenFarAway(false);
        stands.put(stand.getUniqueId(), npc.point());
        return stand;
    }

    /**
     * Our stands that are not of this run, anywhere: left at a point that moved while the server
     * was stopped (the old Shop name, Abel 1/12), or by a crash.
     */
    private void removeStrays(Iterable<Entity> entities) {
        for (Entity entity : entities) {
            if (entity instanceof ArmorStand && entity.getCustomName() != null
                    && entity.getCustomName().startsWith(MARKER) && !stands.containsKey(entity.getUniqueId())) {
                entity.remove();
            }
        }
    }

    /** The same in a chunk of the lobby loaded later. */
    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.getWorld().equals(state.world())) {
            removeStrays(java.util.Arrays.asList(event.getChunk().getEntities()));
        }
    }

    /** Stands left by an earlier run (a crash skips onDisable): ours start with the marker. */
    private void removeOldStands(Location at) {
        for (Entity entity : at.getWorld().getNearbyEntities(at, 1.5, 3, 1.5)) {
            if (entity instanceof ArmorStand && entity.getCustomName() != null
                    && entity.getCustomName().startsWith(MARKER) && !stands.containsKey(entity.getUniqueId())) {
                entity.remove();
            }
        }
    }

    /** The Minecraft yaw that looks from (x, z) to (toX, toZ): 0 is south (+z), 90 is west (-x). */
    static float yawTowards(double x, double z, double toX, double toZ) {
        double dx = toX - x;
        double dz = toZ - z;
        if (dx == 0 && dz == 0) {
            return 0f;
        }
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    // --- Clicks and protection ------------------------------------------------------------------

    private void click(Player player, String point) {
        LobbyNpc npc = point == null ? null : settings.npc(point);
        if (npc == null || (npc.kind() != LobbyNpc.Kind.MODES && npc.kind() != LobbyNpc.Kind.SHOP
                && npc.kind() != LobbyNpc.Kind.SELECTOR && npc.kind() != LobbyNpc.Kind.PRODUCT) || !state.isProtected(player)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastClick.put(player.getUniqueId(), now);
        if (last != null && now - last < CLICK_COOLDOWN_MS) {
            return;
        }
        if (npc.kind() == LobbyNpc.Kind.SHOP) {
            if (shop != null) {
                shop.accept(player);
            }
            return;
        }
        if (npc.kind() == LobbyNpc.Kind.SELECTOR) {
            displays.openSelector(player, npc);
            return;
        }
        if (npc.kind() == LobbyNpc.Kind.PRODUCT) {
            // its links in the chat, as /discord and /store give theirs
            for (String line : npc.links()) {
                player.sendMessage(line);
            }
            return;
        }
        if (npc.category() != null) {
            menu.openCategory(player, npc.category());
        } else if (npc.modeIds().size() == 1 && queues.isPlayable(npc.modeIds().get(0))) {
            GameMode mode = settings.catalog().get(npc.modeIds().get(0));
            menu.toggle(player, mode);
        } else {
            menu.openNpc(player, npc);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (stands.containsKey(event.getRightClicked().getUniqueId())) {
            event.setCancelled(true);
            click(event.getPlayer(), stands.get(event.getRightClicked().getUniqueId()));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onManipulate(PlayerArmorStandManipulateEvent event) {
        if (stands.containsKey(event.getRightClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent event) {
        if (!stands.containsKey(event.getEntity().getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        if (event instanceof EntityDamageByEntityEvent
                && ((EntityDamageByEntityEvent) event).getDamager() instanceof Player) {
            click((Player) ((EntityDamageByEntityEvent) event).getDamager(), stands.get(event.getEntity().getUniqueId()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        if (event.getWorld().equals(state.world())
                && keptChunks.contains(key(event.getChunk().getX(), event.getChunk().getZ()))) {
            event.setCancelled(true);
        }
    }

    /** The NPC points that config.yml names and no /lobby point places yet. */
    List<String> missingPoints() {
        List<String> missing = new ArrayList<>();
        for (LobbyNpc npc : settings.npcs()) {
            if (points.get(npc.point()) == null) {
                missing.add(npc.point());
            }
            if (npc.podiumSelector() != null && points.get(npc.podiumSelector()) == null) {
                missing.add(npc.podiumSelector());
            }
        }
        return missing;
    }
}
