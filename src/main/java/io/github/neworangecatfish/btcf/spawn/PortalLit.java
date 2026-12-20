package io.github.neworangecatfish.btcf.spawn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The hardmode countdown starts when a Nether portal is lit in the overworld, not when the player first steps through it
 * (owner, playtest 2, 2026-12-20: "hard mode only starts when you light the portal"). Since 2026-12-20 later the same day the
 * hardmode itself begins {@code hardmode-warning-days} (3) days after that, see {@link HardmodeCountdown}; it then sets
 * {@link WorldProgressData#netherReached}, so the Nightmare stage, the Blood Moon, the new moon gloom and the M.E.A. level
 * follow it.
 */
@Mod.EventBusSubscriber(modid = io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID)
public final class PortalLit {
    private PortalLit() {}

    @SubscribeEvent
    public static void onPortalSpawn(BlockEvent.PortalSpawnEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        HardmodeCountdown.start(level.getServer());
    }
}
