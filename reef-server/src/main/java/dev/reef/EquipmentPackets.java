package dev.reef;

import io.papermc.paper.util.sanitizer.HiddenComponents;
import io.papermc.paper.util.sanitizer.ItemObfuscationSession;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

/**
 * Smaller and fewer packets about what others wear and hold.
 * Every hit takes durability off four pieces of armour, and vanilla then sends all four again, lore and all, to everyone nearby.
 */
public final class EquipmentPackets {

    private EquipmentPackets() {
    }

    /** How much of an item is left out of equipment packets, {@code configured} being Paper's own setting. */
    public static ItemObfuscationSession.ObfuscationLevel level(final ItemObfuscationSession.ObfuscationLevel configured) {
        return ReefConfig.slimEquipmentPackets ? ItemObfuscationSession.ObfuscationLevel.ALL : configured;
    }

    /** Whether both items look the same on someone else, so there is nothing to send. */
    public static boolean looksSame(final ItemStack before, final ItemStack after) {
        if (!ReefConfig.slimEquipmentPackets || before.isEmpty() || after.isEmpty() || !before.is(after.getItem())) {
            return false;
        }
        // a broken elytra and the enchantment glint are visible
        if (before.isBroken() != after.isBroken() || before.hasFoil() != after.hasFoil()) {
            return false;
        }
        return visiblePartsMatch(before, after) && visiblePartsMatch(after, before);
    }

    private static boolean visiblePartsMatch(final ItemStack one, final ItemStack other) {
        for (final Map.Entry<DataComponentType<?>, Optional<?>> entry : one.getComponentsPatch().entrySet()) {
            final DataComponentType<?> type = entry.getKey();
            if (!HiddenComponents.contains(type) && !Objects.equals(one.get(type), other.get(type))) {
                return false;
            }
        }
        return true;
    }
}
