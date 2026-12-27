package io.github.neworangecatfish.oat.mixin.mekanism.sleepwalls;

import io.github.neworangecatfish.oat.mekanism.Sleeper;
import io.github.neworangecatfish.oat.mekanism.WallSleep;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mekanism.common.tile.base.TileEntityMekanism", remap = false)
public abstract class TileEntityMekanismMixin implements Sleeper {
    private static final String TICK = "tickServer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lmekanism/common/tile/base/TileEntityMekanism;)V";

    @Shadow
    public int ticker;
    @Shadow
    private boolean updateComparators;

    @Unique
    private LevelChunk oat$bed;
    /** Ticks run since placed, loaded or woken. A block gets this long to do what it has to before it may sleep. */
    @Unique
    private int oat$awake;
    /** Game time of the last tick before it slept, to count the skipped ticks on waking. */
    @Unique
    private long oat$lastTick = -1;

    @Override
    public LevelChunk oat$bed() {
        return oat$bed;
    }

    @Override
    public void oat$setBed(LevelChunk chunk) {
        oat$bed = chunk;
    }

    @Inject(method = TICK, at = @At("HEAD"))
    private static void oat$beforeTick(Level level, BlockPos pos, BlockState state, TileEntityMekanism tile, CallbackInfo ci) {
        TileEntityMekanismMixin self = (TileEntityMekanismMixin) (Object) tile;
        if (self.oat$lastTick >= 0) {
            // Ticked again after a sleep: by a wake call, or because the game itself re-listed it (its block state changed).
            WallSleep.wake(tile);
            self.ticker += (int) Math.max(0, level.getGameTime() - self.oat$lastTick - 1);
            self.oat$lastTick = -1;
            self.oat$awake = 0;
        }
    }

    @Inject(method = TICK, at = @At("RETURN"))
    private static void oat$afterTick(Level level, BlockPos pos, BlockState state, TileEntityMekanism tile, CallbackInfo ci) {
        TileEntityMekanismMixin self = (TileEntityMekanismMixin) (Object) tile;
        if (++self.oat$awake < 40) {
            return;
        }
        self.oat$awake = 20; // not now: look again in a second
        if (WallSleep.atRest(tile, self.updateComparators && tile.supportsComparator())) {
            WallSleep.sleep(tile);
            if (self.oat$bed != null) {
                self.oat$lastTick = level.getGameTime();
            }
        }
    }

    @Inject(method = "markDirtyComparator()V", at = @At("HEAD"))
    private void oat$comparatorChanged(CallbackInfo ci) {
        // Also called for blocks without a comparator reading (a cell in a charging matrix, every tick): nothing to do then.
        if (((TileEntityMekanism) (Object) this).supportsComparator()) {
            WallSleep.wake(this);
        }
    }
}
