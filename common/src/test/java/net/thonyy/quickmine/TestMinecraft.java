package net.thonyy.quickmine;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;

/** Boots the game registries for unit tests that create items or blocks. */
public final class TestMinecraft {
    private static boolean initialized;

    private TestMinecraft() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // Since 26.1, item components (durability, tool rules) are bound when the registries load,
        // not when the item is registered.
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
                .forEach(DataComponentInitializers.PendingComponents::apply);
        initialized = true;
    }
}
