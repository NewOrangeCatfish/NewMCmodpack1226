package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.ToggleRules;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Nightmare Mode (1.1.6): mob spawners in the Nether survive explosions (the add-on gives them resistance 2000 there). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SpawnerGuard {
    private SpawnerGuard() {}

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate e) {
        if (!NightmareState.enabled()) {
            return;
        }
        Level level = e.getLevel();
        guard(level, e.getAffectedBlocks());
    }

    /** Removes Nether spawners from a blast's block list; returns how many were spared. */
    public static int guard(Level level, java.util.List<BlockPos> blocks) {
        boolean nether = level.dimension() == Level.NETHER;
        int before = blocks.size();
        blocks.removeIf(pos -> ToggleRules.spawnerSurvives(nether, level.getBlockState(pos).is(Blocks.SPAWNER)));
        return before - blocks.size();
    }
}
