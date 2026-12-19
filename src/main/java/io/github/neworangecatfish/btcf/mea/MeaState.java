package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.server.MinecraftServer;

/** The Mobs Enhancement Addon switch and the world level it reads (see {@link MeaRules#level}). */
public final class MeaState {
    private static int level;
    private static Boolean forceEnabled;
    private static Integer forceLevel;

    private MeaState() {}

    public static boolean enabled() {
        return forceEnabled != null ? forceEnabled : BtcfConfig.meaEnabled();
    }

    public static int level() {
        return forceLevel != null ? forceLevel : level;
    }

    public static void refresh(MinecraftServer server) {
        WorldProgressData w = WorldProgressData.get(server);
        level = MeaRules.level(w.netherReached, w.witherSummoned, w.endReached);
    }

    /** Test hooks. */
    public static void forceEnabled(Boolean on) {
        forceEnabled = on;
    }

    public static void forceLevel(Integer l) {
        forceLevel = l;
    }
}
