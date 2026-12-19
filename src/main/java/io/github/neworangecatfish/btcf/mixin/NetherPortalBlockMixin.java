package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW NetherPortalBlock.randomUpdateTick: in the overworld a portal block has a 1 in 10 chance per random tick to possess one creature within 16 blocks. */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"))
    private void btcf$souls(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (level.dimension() == Level.OVERWORLD && random.nextInt(Possession.PORTAL_CHANCE) == 0) {
            Possession.attemptAroundBlock(level, pos, 1, 16, Possession.SRC_NETHER_PORTAL);
        }
    }
}
