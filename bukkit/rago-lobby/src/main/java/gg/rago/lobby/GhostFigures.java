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
import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityAnimation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityHeadLook;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnPlayer;
import gg.rago.lobby.api.GhostFigure;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The figures of players that only some clients see, under a name and a skin of their own (the
 * ghosts of Ghost Ranked, whose owner may be offline): sent as the replays send their players
 * ({@link ReplayViewer}), a profile of its own ({@link FakePlayer#steveId}) in the tab list for the
 * two seconds the 1.8 client needs to make the entity, then moved, crouched, sprinting, holding an
 * item and swinging as the game says. Not the {@link PlayerClones} of the Decoy: those need their
 * owner online and in the viewer's tab list. Nothing reaches the server's world; a click on a figure
 * is cancelled. Main thread only, but the clicks.
 */
final class GhostFigures {

    /** The ids of the figures: far from the server's own, the fakes' (1.6e9), the replays' (1.7e9) and the clones' (1.8e9). */
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1_900_000_000);
    /** How long the figure stays in the tab list: the client needs the entry to create the player. */
    private static final long TAB_LIST_TICKS = 40L;
    private static final int SKIN_PARTS = 10;
    private static final byte ALL_PARTS = 0x7F;
    /** The first byte of a 1.8 entity's metadata: crouched, sprinting. */
    private static final byte SNEAKING = 0x02;
    private static final byte SPRINTING = 0x08;
    /** The longest name of a 1.8 profile. */
    static final int MAX_NAME = 16;

    private final Plugin plugin;
    private final Map<Integer, Figure> byId = new ConcurrentHashMap<>();
    private PacketListenerCommon listener;

    GhostFigures(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Cancels the clicks on the figures: the server has no entity of that id. */
    void start() {
        listener = PacketEvents.getAPI().getEventManager().registerListener(new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                if (event.getPacketType() != PacketType.Play.Client.INTERACT_ENTITY) {
                    return;
                }
                if (byId.containsKey(new WrapperPlayClientInteractEntity(event).getEntityId())) {
                    event.setCancelled(true);
                }
            }
        });
    }

    /** Every figure goes, and the clicks are no longer listened to. */
    void stop() {
        for (Figure figure : new ArrayList<>(byId.values())) {
            figure.remove();
        }
        if (listener != null) {
            PacketEvents.getAPI().getEventManager().unregisterListener(listener);
            listener = null;
        }
    }

    /** The name a profile can hold: at most 16 characters, colour codes included. */
    static String profileName(String name) {
        String shown = name == null || name.isEmpty() ? "Ghost" : name;
        return shown.length() > MAX_NAME ? shown.substring(0, MAX_NAME) : shown;
    }

    /** A figure with this name and skin ("" for none: Steve) at this place, for these viewers (the bots left out). */
    GhostFigure spawn(String name, String skinValue, String skinSignature, Location at, Collection<? extends Player> viewers) {
        List<Player> shown = new ArrayList<>();
        for (Player viewer : viewers) {
            if (viewer.isOnline() && !RagoBots.isBot(viewer) && viewer.getWorld().equals(at.getWorld())) {
                shown.add(viewer);
            }
        }
        Skin skin = Skin.of(skinValue, skinSignature);
        UserProfile profile = new UserProfile(FakePlayer.steveId(), profileName(name), skin == null
                ? Collections.<TextureProperty>emptyList()
                : Collections.singletonList(new TextureProperty("textures", skin.value(), skin.signature())));
        Figure figure = new Figure(NEXT_ID.getAndIncrement(), profile, at);
        byId.put(figure.id, figure);
        for (Player viewer : shown) {
            figure.show(viewer);
        }
        return figure;
    }

    private static com.github.retrooper.packetevents.protocol.world.Location position(Location at) {
        return new com.github.retrooper.packetevents.protocol.world.Location(at.getX(), at.getY(), at.getZ(), at.getYaw(),
                at.getPitch());
    }

    private final class Figure implements GhostFigure {
        final int id;
        final UserProfile profile;
        final List<UUID> viewers = new ArrayList<>();
        /** Where it is now, for a viewer who comes later ({@link #show}). */
        Location at;
        byte flags;
        Material held = Material.AIR;
        short heldData;
        volatile boolean removed;

        Figure(int id, UserProfile profile, Location at) {
            this.id = id;
            this.profile = profile;
            this.at = at.clone();
        }

        void send(PacketWrapper<?> packet) {
            for (UUID viewer : viewers) {
                Player player = Bukkit.getPlayer(viewer);
                if (player != null) {
                    PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
                }
            }
        }

        void sendTo(Player player, PacketWrapper<?> packet) {
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
        }

        /**
         * The figure appears for this viewer where it is now, as it is: its profile in the viewer's tab
         * list for the two seconds the client needs, its crouch, its sprint and its item.
         */
        @Override
        public void show(Player viewer) {
            if (removed || viewers.contains(viewer.getUniqueId()) || RagoBots.isBot(viewer) || !viewer.isOnline()
                    || !viewer.getWorld().equals(at.getWorld())) {
                return;
            }
            viewers.add(viewer.getUniqueId());
            final UUID viewerId = viewer.getUniqueId();
            sendTo(viewer, new WrapperPlayServerPlayerInfo(WrapperPlayServerPlayerInfo.Action.ADD_PLAYER,
                    new WrapperPlayServerPlayerInfo.PlayerData(null, profile,
                            com.github.retrooper.packetevents.protocol.player.GameMode.SURVIVAL, 0)));
            List<EntityData<?>> metadata = new ArrayList<>();
            metadata.add(new EntityData<>(SKIN_PARTS, EntityDataTypes.BYTE, ALL_PARTS));
            metadata.add(new EntityData<>(0, EntityDataTypes.BYTE, flags));
            sendTo(viewer, new WrapperPlayServerSpawnPlayer(id, profile.getUUID(), position(at), metadata));
            sendTo(viewer, new WrapperPlayServerEntityHeadLook(id, at.getYaw()));
            if (held != Material.AIR) {
                sendTo(viewer, new WrapperPlayServerEntityEquipment(id, Collections.singletonList(new Equipment(
                        EquipmentSlot.MAIN_HAND, SpigotConversionUtil.fromBukkitItemStack(new ItemStack(held, 1, heldData))))));
            }
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player still = Bukkit.getPlayer(viewerId);
                if (still != null) {
                    sendTo(still, new WrapperPlayServerPlayerInfo(WrapperPlayServerPlayerInfo.Action.REMOVE_PLAYER,
                            new WrapperPlayServerPlayerInfo.PlayerData(null, profile,
                                    com.github.retrooper.packetevents.protocol.player.GameMode.SURVIVAL, 0)));
                }
            }, TAB_LIST_TICKS);
        }

        @Override
        public void moveTo(Location at, boolean sneaking, boolean sprinting) {
            if (removed) {
                return;
            }
            this.at = at.clone();
            send(new WrapperPlayServerEntityTeleport(id, position(at), false));
            send(new WrapperPlayServerEntityHeadLook(id, at.getYaw()));
            byte now = (byte) ((sneaking ? SNEAKING : 0) | (sprinting ? SPRINTING : 0));
            if (now != flags) {
                flags = now;
                List<EntityData<?>> metadata = new ArrayList<>();
                metadata.add(new EntityData<>(0, EntityDataTypes.BYTE, now));
                send(new WrapperPlayServerEntityMetadata(id, metadata));
            }
        }

        @Override
        @SuppressWarnings("deprecation") // getDurability: the data of a 1.8 item
        public void hold(ItemStack item) {
            Material type = item == null ? Material.AIR : item.getType();
            short data = item == null ? 0 : item.getDurability();
            if (removed || type == held && data == heldData) {
                return;
            }
            held = type;
            heldData = data;
            ItemStack shown = type == Material.AIR ? new ItemStack(Material.AIR) : new ItemStack(type, 1, data);
            send(new WrapperPlayServerEntityEquipment(id, Collections.singletonList(
                    new Equipment(EquipmentSlot.MAIN_HAND, SpigotConversionUtil.fromBukkitItemStack(shown)))));
        }

        @Override
        public void swing() {
            if (!removed) {
                send(new WrapperPlayServerEntityAnimation(id, WrapperPlayServerEntityAnimation.EntityAnimationType.SWING_MAIN_ARM));
            }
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
