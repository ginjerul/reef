package io.papermc.paper.util.sanitizer;

import net.minecraft.core.component.DataComponentType;

/** Reef: opens Paper's list of item parts that others can't see to {@link dev.reef.EquipmentPackets}. */
public final class HiddenComponents {

    private HiddenComponents() {
    }

    public static boolean contains(final DataComponentType<?> type) {
        return ItemObfuscationBinding.BASE_OVERRIDERS.contains(type);
    }
}
