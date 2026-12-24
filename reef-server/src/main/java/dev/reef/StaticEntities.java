package dev.reef;

import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Entities that plugins use as props: invisible solid blocks, item stands, model parts. They have nothing to do in a
 * tick, but vanilla runs the whole living entity code for each of them, 20 times a second.
 * A plugin opts in by giving the entity the scoreboard tag {@value #TAG}; nothing else is affected.
 */
public final class StaticEntities {

    public static final String TAG = "reef_static";

    private StaticEntities() {
    }

    public static boolean isStatic(final Set<String> tags) {
        return !tags.isEmpty() && tags.contains(TAG);
    }

    /** True if the entity and everything on it is static and was only kept in place. */
    public static boolean skipTick(final Entity entity) {
        if (!ReefConfig.staticEntities || !entity.isAlive() || entity.isPassenger()) {
            return false;
        }
        for (final Entity passenger : entity.getPassengers()) {
            if (!passenger.reefStatic || !passenger.isAlive() || passenger instanceof Player || passenger.isVehicle()) {
                return false;
            }
        }
        entity.tickCount++;
        for (final Entity passenger : entity.getPassengers()) {
            passenger.tickCount++;
            if (passenger.reefVehicleX != entity.getX() || passenger.reefVehicleY != entity.getY() || passenger.reefVehicleZ != entity.getZ()) {
                passenger.reefVehicleX = entity.getX();
                passenger.reefVehicleY = entity.getY();
                passenger.reefVehicleZ = entity.getZ();
                passenger.setOldPosAndRot();
                entity.positionRider(passenger);
            }
        }
        return true;
    }

    public static boolean skipTracking(final Entity entity) {
        return ReefConfig.staticEntities && (entity.getId() + entity.level().getGameTime() & 3) != 0;
    }
}
