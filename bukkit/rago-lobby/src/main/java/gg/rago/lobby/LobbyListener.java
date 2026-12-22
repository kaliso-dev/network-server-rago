package gg.rago.lobby;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.spigotmc.event.player.PlayerSpawnLocationEvent;

/**
 * The lobby rules. In the lobby world, outside the build mode: nobody takes damage or gets
 * hungry, nothing is built, broken, dropped or picked up, the hotbar stays as it is, and falling
 * into the void brings you back to the spawn. Other worlds (games, the KB test world, build
 * worlds) are left alone.
 *
 * <p>Joining and coming back to the lobby world are handled at the HIGHEST priority, after
 * RagoBuildTools, which sets the game mode of its build worlds at the normal priority.
 */
final class LobbyListener implements Listener {

    /**
     * A right click with some items (the fishing rod of the grappling hook) also swings the arm,
     * which the server reads as a left click in the air: a left click this soon after a right click
     * is that swing, not a click of the player.
     */
    static final long SWING_AFTER_USE_MS = 200L;

    private final RagoLobby lobby;
    private final LobbyState state;
    private final Visibility visibility;
    /** When each player last right clicked with a lobby item. */
    private final java.util.Map<java.util.UUID, Long> lastUse = new java.util.HashMap<>();

    LobbyListener(RagoLobby lobby, LobbyState state, Visibility visibility) {
        this.lobby = lobby;
        this.state = state;
        this.visibility = visibility;
    }

    // --- Arriving and leaving -------------------------------------------------------------------

    /**
     * The player comes into the server at the lobby spawn, in the lobby world. Teleported there
     * only by the join below, from another world (the default world on a first arrival, the arena
     * world after leaving in a game), the server would add them to the lobby world inside the join
     * event, before the tab list entry it sends the others after it: the others get the body first,
     * and a 1.8.9 client draws none (only the line above the name is left). The join's teleport is
     * then in the same world, and the body comes after the tab list entry.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawnLocation(PlayerSpawnLocationEvent event) {
        // a RagoBot of a game's own comes straight into its game (Bot Lanes), never into the lobby
        Location arrival = RagoBots.arrivalOf(event.getPlayer().getUniqueId());
        event.setSpawnLocation(arrival != null ? arrival : state.spawn());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        event.setJoinMessage(null);
        if (RagoBots.isGameBot(event.getPlayer())) {
            // a RagoBot of a game's own: in its game at once, its game sets it up; no lobby, no arrival line
            return;
        }
        if (RagoBots.isBot(event.getPlayer())) {
            // RagoBot: in the lobby state, without a player's welcome, stats nor Hypixel profile
            lobby.sendToLobby(event.getPlayer(), true);
            return;
        }
        lobby.joined(event.getPlayer());
        lobby.sendToLobby(event.getPlayer(), true);
    }

    /** MONITOR: the game plugins see the player leave their game first, at the normal priority. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        event.setQuitMessage(null);
        lastUse.remove(event.getPlayer().getUniqueId());
        lobby.forget(event.getPlayer());
    }

    /** A player teleported into the lobby world by a command gets the lobby state. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (player.getWorld().equals(state.world()) && !state.isInGame(player) && !state.isBuilding(player)) {
            lobby.resetForLobby(player);
        } else if (event.getFrom().equals(state.world()) && !state.isInGame(player)) {
            // Left the lobby without a game (a /monde tp, for example): no longer waits in a queue.
            // Into a game, the queue decides: a training keeps the player's place.
            lobby.queues().leave(player, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!state.isInGame(player) && player.getWorld().equals(state.world())) {
            event.setRespawnLocation(state.spawn());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo().getY() < lobby.settings().voidHeight() && state.isInLobby(event.getPlayer())) {
            event.getPlayer().teleport(state.spawn());
            event.getPlayer().setFallDistance(0f);
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ() && event.getFrom().getY() == event.getTo().getY()) {
            return;
        }
        Player player = event.getPlayer();
        if (state.isProtected(player) && !player.isFlying()
                && event.getTo().clone().subtract(0, 0.2, 0).getBlock().getType() == Material.SLIME_BLOCK) {
            lobby.gadgets().slime(player, lobby.settings().slimeForward(), lobby.settings().slimeUp());
        }
    }

    // --- Hotbar ---------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && lobby.queues().rooms().useItem(player, event.getItem())) {
            // the items of the waiting lobby of a private game: the settings, the teams
            event.setUseItemInHand(Event.Result.DENY);
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setCancelled(true);
            return;
        }
        if (!state.isProtected(player)) {
            return;
        }
        if (event.getAction() == Action.PHYSICAL) {
            // Farmland, tripwires and pressure plates: no trampling. Plates still work for parkour later.
            if (event.getClickedBlock() != null && event.getClickedBlock().getType().name().equals("SOIL")) {
                event.setCancelled(true);
            }
            return;
        }
        if (event.getClickedBlock() != null && lobby.daily() != null && lobby.daily().isChest(event.getClickedBlock())) {
            // The daily chest of the spawn, whatever is in the hand.
            event.setCancelled(true);
            lobby.daily().claimAtChest(player);
            return;
        }
        // Chests, doors, buttons and the like are not used in the lobby.
        event.setUseInteractedBlock(Event.Result.DENY);
        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && lobby.useExtra(player, event.getItem())) {
            // The item of another plugin in the last slot, as the red dye of an event (setHotbarExtra).
            event.setUseItemInHand(Event.Result.DENY);
            event.setCancelled(true);
            return;
        }
        HotbarItem item = HotbarItem.of(event.getItem());
        if (item == null) {
            return;
        }
        event.setUseItemInHand(Event.Result.DENY);
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            lastUse.put(player.getUniqueId(), now);
            if (!lobby.clickBoard(player, false)) {
                // A right click on a leaderboard goes to the board, not to the item in the hand.
                lobby.use(player, item);
            }
        } else if (item.gadget() && (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK)
                && !swingOfUse(lastUse.get(player.getUniqueId()), now) && !lobby.aimsAtBoard(player)) {
            // A left click on a leaderboard goes to the board (onSwing), not to the gadgets.
            lobby.openGadgets(player);
        }
    }

    /** Every left click swings the arm, on a block, an entity or the air: a leaderboard aimed at takes it. */
    @EventHandler(priority = EventPriority.LOW)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() == PlayerAnimationType.ARM_SWING && state.isProtected(event.getPlayer())
                && !swingOfUse(lastUse.get(event.getPlayer().getUniqueId()), System.currentTimeMillis())) {
            lobby.clickBoard(event.getPlayer(), true);
        }
    }

    /** True if a swing at {@code now} comes from the right click at {@code used} (null: none). */
    static boolean swingOfUse(Long used, long now) {
        return used != null && now - used >= 0 && now - used < SWING_AFTER_USE_MS;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        if (event.getView().getTopInventory().getHolder() instanceof KitEditor.Holder) {
            // The kit editor decides: the items of the kit move in the player's own inventory.
            lobby.kitEditor().click(event, (KitEditor.Holder) event.getView().getTopInventory().getHolder());
            return;
        }
        if (event.getView().getTopInventory().getHolder() instanceof HypixelMenu.Holder) {
            event.setCancelled(true);
            return;
        }
        if (event.getView().getTopInventory().getHolder() instanceof ClickMenu) {
            event.setCancelled(true);
            ClickMenu menu = (ClickMenu) event.getView().getTopInventory().getHolder();
            if (event.getRawSlot() >= 0 && event.getRawSlot() < menu.size()) {
                menu.click(player, event.getRawSlot(), event.isRightClick());
            }
            return;
        }
        if (event.getView().getTopInventory().getHolder() instanceof ModeMenu.Holder) {
            event.setCancelled(true);
            if (event.getRawSlot() >= 0 && event.getRawSlot() < event.getView().getTopInventory().getSize()) {
                lobby.menu().click(player, (ModeMenu.Holder) event.getView().getTopInventory().getHolder(),
                        event.getRawSlot());
            }
            return;
        }
        if (state.isProtected(player)) {
            event.setCancelled(true);
        }
    }

    /** The menu of the Daily Chest closed during its spin: the reward at once. */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player && lobby.daily() != null) {
            lobby.daily().closed((Player) event.getPlayer(), event.getInventory());
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof KitEditor.Holder) {
            lobby.kitEditor().drag(event, (KitEditor.Holder) event.getView().getTopInventory().getHolder());
            return;
        }
        if (event.getView().getTopInventory().getHolder() instanceof ModeMenu.Holder
                || event.getView().getTopInventory().getHolder() instanceof HypixelMenu.Holder
                || event.getView().getTopInventory().getHolder() instanceof ClickMenu
                || (event.getWhoClicked() instanceof Player && state.isProtected((Player) event.getWhoClicked()))) {
            event.setCancelled(true);
        }
    }

    // --- Protection -----------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player && state.isInLobby((Player) entity)) {
            event.setCancelled(true);
            if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
                entity.teleport(state.spawn());
                entity.setFallDistance(0f);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player && state.isInLobby((Player) event.getEntity())) {
            event.setCancelled(true);
            ((Player) event.getEntity()).setFoodLevel(20);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (lobby.daily() != null && lobby.daily().isChest(event.getBlock())) {
            // Even in build mode (Abel broke it by accident, 1/12): it moves with its point.
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.GRAY + "The daily reward chest stays: move it with /lobby point "
                    + lobby.settings().dailyPoint() + ".");
            return;
        }
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(PlayerPickupItemEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        guard(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (event.getEntity().getWorld().equals(state.world())) {
            if (!(event.getRemover() instanceof Player) || state.isProtected((Player) event.getRemover())) {
                event.setCancelled(true);
            }
        }
    }

    private void guard(Player player, Cancellable event) {
        if (state.isProtected(player)) {
            event.setCancelled(true);
        }
    }

    // --- The lobby world itself -----------------------------------------------------------------

    /** Never rain on the server: in the lobby and in every other world (maps, arenas, games). */
    @EventHandler(ignoreCancelled = true)
    public void onWeather(WeatherChangeEvent event) {
        if (event.toWeatherState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onThunder(ThunderChangeEvent event) {
        if (event.toThunderState()) {
            event.setCancelled(true);
        }
    }

    /** A world loaded (a map, the copy of one for a game): a clear sky at noon, for good. */
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        RagoLobby.clearSky(event.getWorld());
    }

    @EventHandler(ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (event.getLocation().getWorld().equals(state.world())
                && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) {
            event.setCancelled(true);
        }
    }

    static String noPermission() {
        return ChatColor.RED + "This command is for the staff.";
    }

    /** A potion drunk (invisibility): the names above the heads follow at once, not within a second. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        if (event.getItem().getType() == Material.POTION) {
            lobby.getServer().getScheduler().runTask(lobby, lobby::refreshBoards);
        }
    }
}
