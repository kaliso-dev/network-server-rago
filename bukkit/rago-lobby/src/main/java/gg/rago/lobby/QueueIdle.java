package gg.rago.lobby;

import gg.rago.game.GameMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * A player who waits in a queue without a move for {@link #IDLE_MILLIS} (away from the keyboard)
 * leaves it, so that nobody gets a game against a player who is not there; a click on the line they
 * get puts them back in it. Hypixel sends such players to its limbo.
 */
final class QueueIdle implements Listener {

    /** Five minutes without moving, looking around, clicking or typing. */
    static final long IDLE_MILLIS = 5 * 60_000L;

    private final RagoLobby lobby;
    /** When each player last did something (the chat is async: a concurrent map). */
    private final Map<UUID, Long> lastActive = new ConcurrentHashMap<>();

    QueueIdle(RagoLobby lobby) {
        this.lobby = lobby;
    }

    /** True once a player has done nothing since {@code lastActiveMillis} for {@link #IDLE_MILLIS}. */
    static boolean idle(long lastActiveMillis, long nowMillis) {
        return nowMillis - lastActiveMillis >= IDLE_MILLIS;
    }

    /** Each second: the idle players leave their queues. */
    void tick() {
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Long last = lastActive.get(player.getUniqueId());
            if (last == null) {
                lastActive.put(player.getUniqueId(), now);
                continue;
            }
            List<GameMode> waiting = lobby.queues().queuesOf(player);
            if (waiting.isEmpty() || !idle(last, now)) {
                continue;
            }
            lobby.queues().leave(player, false);
            if (!lobby.queues().queuesOf(player).isEmpty()) {
                continue;
            }
            player.sendMessage(ChatColor.YELLOW + "You left the queue: you have not moved for 5 minutes.");
            ChatLine line = new ChatLine().text("Back in it: ", "gray");
            for (GameMode mode : waiting) {
                String name = ChatColor.stripColor(mode.name());
                line.text(" ", "gray").button("[" + name.toUpperCase(java.util.Locale.ROOT) + "]", "green",
                        "/queue " + mode.id(), "Join the queue for " + name + " again");
            }
            line.send(player);
        }
    }

    private void active(Player player) {
        lastActive.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()
                || from.getYaw() != to.getYaw() || from.getPitch() != to.getPitch()) {
            active(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncPlayerChatEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSlot(PlayerItemHeldEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player) {
            active((Player) event.getWhoClicked());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        active(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastActive.remove(event.getPlayer().getUniqueId());
    }
}
