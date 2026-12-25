package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.VanillaBlockRules;
import io.github.neworangecatfish.btcf.world.PassableLeaves;
import io.github.neworangecatfish.btcf.worldgen.BrickAging;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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

    /** BTW: leaves have no collision (see {@link PassableLeaves}). The full descriptor picks the 3-argument overload. */
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void btcf$passableLeaves(BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (PassableLeaves.passable((BlockBehaviour.BlockStateBase) (Object) this, context)) {
            cir.setReturnValue(Shapes.empty());
        }
    }

    /** The 2-argument overload reads a cached shape, so it needs the same rule (no entity: nobody is a jungle spider). */
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void btcf$passableLeavesCached(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir) {
        if (PassableLeaves.passable((BlockBehaviour.BlockStateBase) (Object) this, CollisionContext.empty())) {
            cir.setReturnValue(Shapes.empty());
        }
    }

    /** BTW: stone bricks age under water and lava (see {@link BrickAging}), so they need random ticks. */
    @Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
    private void btcf$bricksTick(CallbackInfoReturnable<Boolean> cir) {
        if (BrickAging.ages(((BlockBehaviour.BlockStateBase) (Object) this).getBlock())) cir.setReturnValue(true);
    }

    @Inject(method = "randomTick", at = @At("HEAD"))
    private void btcf$brickAging(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        BlockState state = level.getBlockState(pos);
        if (BrickAging.ages(state.getBlock())) BrickAging.randomTick(level, pos, state, random);
    }
}
