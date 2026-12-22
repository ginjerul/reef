package dev.reef.sharding;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;

/**
 * Shard changes without a loading screen (experimental). The proxy never tells the client that it changed server, so
 * the player keeps the entity id the proxy gave them, their world and their position. Works together with the
 * modified Velocity: that one logs in on the new shard in the background, asks the old shard for a last save
 * ("freeze") and then swaps the connections.
 */
public final class Seamless {
    /** Added by the proxy to the (signed) forwarding data: "entity id" or "entity id;arrive". */
    private static final String PROPERTY = "reef:seamless";
    private static final Identifier CHANNEL = Identifier.fromNamespaceAndPath("reef", "shard");

    private record Arrival(int entityId, boolean seamless) {}

    private static final Map<UUID, Arrival> arrivals = new ConcurrentHashMap<>();
    private static final Set<UUID> arriving = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> frozen = ConcurrentHashMap.newKeySet();

    private Seamless() {
    }

    public static boolean enabled() {
        return Sharding.enabled && Sharding.seamless;
    }

    /** Takes the proxy's message out of the forwarded profile: it is for the server, not part of the player. */
    public static GameProfile readProfile(final GameProfile profile) {
        if (!profile.properties().containsKey(PROPERTY)) {
            return profile;
        }
        final ImmutableMultimap.Builder<String, Property> properties = ImmutableMultimap.builder();
        for (final Property property : profile.properties().values()) {
            if (!PROPERTY.equals(property.name())) {
                properties.put(property.name(), property);
            } else if (enabled()) {
                final String[] parts = property.value().split(";");
                arrivals.put(profile.id(), new Arrival(Integer.parseInt(parts[0]), parts.length > 1));
            }
        }
        return new GameProfile(profile.id(), profile.name(), new PropertyMap(properties.build()));
    }

    /** Before the player's data is loaded. True when their client is already in this world. */
    public static boolean onSpawn(final ServerPlayer player) {
        final Arrival arrival = arrivals.remove(player.getUUID());
        arriving.remove(player.getUUID());
        if (arrival == null) {
            return false;
        }
        player.setId(arrival.entityId());
        if (arrival.seamless()) {
            arriving.add(player.getUUID());
        }
        return arrival.seamless();
    }

    public static boolean keepClientPosition(final ServerPlayer player, final ServerGamePacketListenerImpl connection) {
        if (!arriving.contains(player.getUUID())) {
            return false;
        }
        connection.askClientPosition();
        return true;
    }

    /** The client still has everything the old shard told it, so send what a fresh client would have as default. */
    public static void afterJoin(final ServerPlayer player) {
        if (!arriving.remove(player.getUUID())) {
            return;
        }
        // STOP_RAINING would start a downpour: it sets the rain to full, for a server that then fades it out.
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, player.level().getRainLevel(1.0F)));
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, player.level().getThunderLevel(1.0F)));
        player.refreshEntityData(player);
    }

    /** Nobody joined or left the game, so nobody hears about it. */
    public static boolean isMoving(final ServerPlayer player) {
        return arriving.contains(player.getUUID()) || frozen.contains(player.getUUID());
    }

    /** Teleport ids of two shards must differ: a late answer to the old shard would look like a cheat to the new one. */
    public static int firstTeleportId() {
        return enabled() ? ThreadLocalRandom.current().nextInt(1, 1 << 30) : 0;
    }

    public static boolean onProxyMessage(final ServerPlayer player, final Identifier channel, final byte[] data) {
        if (!CHANNEL.equals(channel)) {
            return false;
        }
        if (enabled()) {
            player.closeContainer(); // puts a stack on the cursor back
            if (Sharding.saveAgain(player)) {
                frozen.add(player.getUUID());
                Sharding.sendToProxy(player, "ReefFrozen");
            }
        }
        return true;
    }

    /** Between the last save and leaving: nothing may change for this player any more. */
    public static boolean isFrozen(final Player player) {
        return !frozen.isEmpty() && frozen.contains(player.getUUID());
    }

    static void unfreeze(final UUID uuid) {
        frozen.remove(uuid);
    }
}
