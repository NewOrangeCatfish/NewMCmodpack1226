package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.VanillaBlockRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BTW hardness for vanilla blocks and "wrong tool" handling: blocks with a BTW wrong-tool drop rule no longer need the
 * correct tool for any drop at all, their loot table (condition btcf:correct_tool) decides between the block and its parts.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void btcf$hardness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        VanillaBlockRules.Rule r = VanillaBlockRules.of(((BlockBehaviour.BlockStateBase) (Object) this).getBlock());
        if (r != null && r.hardness() != null) cir.setReturnValue(r.hardness());
    }

    @Inject(method = "requiresCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void btcf$wrongToolDrops(CallbackInfoReturnable<Boolean> cir) {
        VanillaBlockRules.Rule r = VanillaBlockRules.of(((BlockBehaviour.BlockStateBase) (Object) this).getBlock());
        if (r != null && r.wrongToolDrops()) cir.setReturnValue(false);
    }
}
