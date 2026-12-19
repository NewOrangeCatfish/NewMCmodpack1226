package io.github.neworangecatfish.btcf.tinkers;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

/**
 * Entry point for everything that touches Tinkers' Construct (owner tech tree, docs/TINKERS_JAVA.md).
 *
 * This class names no Tinkers class, so it is safe to load without the mod. {@link TinkersRegistry} and everything
 * else in this package names Tinkers or Mantle classes (compileOnly) and is only loaded from {@link #register}
 * after {@code ModList.isLoaded("tconstruct")}.
 */
public final class TinkersCompat {
    public static final String MOD_ID = "tconstruct";

    private TinkersCompat() {}

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static void register(IEventBus bus) {
        if (loaded()) {
            TinkersRegistry.register(bus);
        }
    }
}
