package gg.rago.lobby;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityHeadLook;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnPlayer;
import gg.rago.lobby.api.PlayerClone;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The clones of players that only the clients see (the Decoy of the Bed Wars modes): a player
 * entity sent with the packets of a player coming into sight, under the player's own UUID, so that
 * each client gives it the name, the skin and the colour of the team it already shows for that
 * player (and the nick: the tab entry is the one {@link Nicks} rewrote). Only sent to the viewers who
 * see the player in their tab list: a 1.8 client needs that entry to make a player entity. Sprinting,
 * wearing the player's armour and holding their item. A hit on it (the client attacks its id) calls
 * back on the main thread; nothing reaches the server's world. Main thread only, but the clicks.
 */
final class PlayerClones {

    /** The ids of the clones: far from the server's own, from the fakes' (1.6e9) and the replays' (1.7e9). */
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1_800_000_000);
    private static final int SKIN_PARTS = 10;
    private static final byte ALL_PARTS = 0x7F;
    /** The first byte of a 1.8 entity's metadata: sprinting. */
    private static final byte SPRINTING = 0x08;

    private final Plugin plugin;
    private final Map<Integer, Clone> byId = new ConcurrentHashMap<>();
    private PacketListenerCommon listener;

    PlayerClones(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Listens to the hits. */
    void start() {
        listener = PacketEvents.getAPI().getEventManager().registerListener(new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                if (event.getPacketType() != PacketType.Play.Client.INTERACT_ENTITY) {
                    return;
                }
                WrapperPlayClientInteractEntity packet = new WrapperPlayClientInteractEntity(event);
                final Clone clone = byId.get(packet.getEntityId());
                if (clone == null) {
                    return;
                }
                event.setCancelled(true);
                if (packet.getAction() != WrapperPlayClientInteractEntity.InteractAction.ATTACK) {
                    return;
                }
                final UUID hitter = event.getUser().getUUID();
                Bukkit.getScheduler().runTask(plugin, () -> clone.hit(hitter));
            }
        });
    }

    /** Every clone goes, and the hits are no longer listened to. */
    void stop() {
        for (Clone clone : new ArrayList<>(byId.values())) {
            clone.remove();
        }
        if (listener != null) {
            PacketEvents.getAPI().getEventManager().unregisterListener(listener);
            listener = null;
        }
    }

    /** A clone of the owner at this place, for these viewers (those who see the owner in their tab list). */
    PlayerClone spawn(Player owner, Location at, ItemStack held, Collection<? extends Player> viewers,
            Consumer<Player> onHit) {
        List<Player> shown = new ArrayList<>();
        for (Player viewer : viewers) {
            if (viewer.isOnline() && !RagoBots.isBot(viewer) && viewer.getWorld().equals(at.getWorld())
                    && (viewer.equals(owner) || viewer.canSee(owner))) {
                shown.add(viewer);
            }
        }
        Clone clone = new Clone(NEXT_ID.getAndIncrement(), owner.getUniqueId(), shown, onHit);
        byId.put(clone.id, clone);
        List<EntityData<?>> metadata = new ArrayList<>();
        metadata.add(new EntityData<>(SKIN_PARTS, EntityDataTypes.BYTE, ALL_PARTS));
        metadata.add(new EntityData<>(0, EntityDataTypes.BYTE, SPRINTING));
        clone.send(new WrapperPlayServerSpawnPlayer(clone.id, owner.getUniqueId(), position(at), metadata));
        clone.send(new WrapperPlayServerEntityHeadLook(clone.id, at.getYaw()));
        ItemStack[] armour = owner.getInventory().getArmorContents();
        EquipmentSlot[] slots = {EquipmentSlot.BOOTS, EquipmentSlot.LEGGINGS, EquipmentSlot.CHEST_PLATE, EquipmentSlot.HELMET};
        for (int i = 0; i < armour.length && i < slots.length; i++) {
            if (armour[i] != null && armour[i].getType() != Material.AIR) {
                clone.send(new WrapperPlayServerEntityEquipment(clone.id,
                        Collections.singletonList(new Equipment(slots[i], SpigotConversionUtil.fromBukkitItemStack(armour[i])))));
            }
        }
        // not the owner's item in hand: that is the item that made the clone
        if (held != null && held.getType() != Material.AIR) {
            clone.send(new WrapperPlayServerEntityEquipment(clone.id,
                    Collections.singletonList(new Equipment(EquipmentSlot.MAIN_HAND, SpigotConversionUtil.fromBukkitItemStack(held)))));
        }
        return clone;
    }

    private static com.github.retrooper.packetevents.protocol.world.Location position(Location at) {
        return new com.github.retrooper.packetevents.protocol.world.Location(at.getX(), at.getY(), at.getZ(), at.getYaw(),
                at.getPitch());
    }

    private final class Clone implements PlayerClone {
        final int id;
        final UUID owner;
        final List<UUID> viewers = new ArrayList<>();
        final Consumer<Player> onHit;
        volatile boolean removed;

        Clone(int id, UUID owner, List<Player> viewers, Consumer<Player> onHit) {
            this.id = id;
            this.owner = owner;
            for (Player viewer : viewers) {
                this.viewers.add(viewer.getUniqueId());
            }
            this.onHit = onHit;
        }

        void send(PacketWrapper<?> packet) {
            for (UUID id : viewers) {
                Player viewer = Bukkit.getPlayer(id);
                if (viewer != null) {
                    PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
                }
            }
        }

        void hit(UUID hitter) {
            Player player = Bukkit.getPlayer(hitter);
            if (removed || player == null || hitter.equals(owner)) {
                return;
            }
            onHit.accept(player);
        }

        @Override
        public void moveTo(Location at) {
            if (removed) {
                return;
            }
            send(new WrapperPlayServerEntityTeleport(id, position(at), false));
            send(new WrapperPlayServerEntityHeadLook(id, at.getYaw()));
        }

        @Override
        public void remove() {
            if (removed) {
                return;
            }
            removed = true;
            byId.remove(id);
            send(new WrapperPlayServerDestroyEntities(id));
        }

        @Override
        public boolean removed() {
            return removed;
        }
    }
}
