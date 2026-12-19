package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW flowers can be crushed by a falling block (FlowerBlock.canBeCrushedByFallingEntity): they break and drop before the block lands. */
@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void btcf$crushFlowers(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        Level level = self.level();
        if (level.isClientSide) return;
        BlockPos pos = self.blockPosition();
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.SMALL_FLOWERS)) level.destroyBlock(pos, true);
    }
}
