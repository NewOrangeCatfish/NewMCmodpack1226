package io.github.neworangecatfish.btcf.endfight;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Called by {@code EndDragonFightMixin}: should vanilla's dragon spawn code be held back in this level? */
public final class EndFightGate {
    private EndFightGate() {}

    public static boolean holdsVanillaDragon(ServerLevel level) {
        if (level.dimension() != Level.END || level.getServer() == null || !EndFightController.available()) {
            return false;
        }
        return EndFightData.get(level.getServer()).machine().holdsVanillaDragon(true);
    }
}
