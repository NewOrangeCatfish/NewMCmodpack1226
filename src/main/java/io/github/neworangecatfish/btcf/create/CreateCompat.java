package io.github.neworangecatfish.btcf.create;

import net.minecraftforge.fml.ModList;

/**
 * The one place that asks whether Create is installed. Nothing in this class touches a Create class, so it is safe
 * to call without Create. Everything that does touch Create lives in {@code create.kinetic} and {@code create.client}
 * and is only reached through a {@link #loaded()} check (the JVM loads a class only when it is first used).
 */
public final class CreateCompat {
    public static final String MOD_ID = "create";
    private static Boolean loaded;

    private CreateCompat() {}

    /** True when Create is installed. Cached after the first call (mods do not change at run time). */
    public static boolean loaded() {
        if (loaded == null) {
            ModList list = ModList.get();
            loaded = list != null && list.isLoaded(MOD_ID);
        }
        return loaded;
    }
}
