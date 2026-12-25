package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.log.FireReplacements;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW logs do not just vanish when fire eats them. Forge calls {@code onCaughtFire} before it replaces the block with fire or
 * air, so a block can not set its own replacement there; this remembers the block at the start of {@code tryCatchFire} and puts
 * the replacement in after fire has destroyed it. {@code tryCatchFire} is a Forge-added method (vanilla's checkBurnOut has one
 * parameter fewer), so it has no obfuscation mapping and the injectors use {@code remap = false}.
 *
 * <p>Fire also spreads into ash (BTW {@code getCanBlockBeReplacedByFire}): vanilla only lights empty blocks, so the empty check in
 * {@code getIgniteOdds} also accepts an ash ground cover block.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
    private static final ThreadLocal<BlockState> btcf$burning = new ThreadLocal<>();

    @Inject(method = "tryCatchFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ILnet/minecraft/util/RandomSource;ILnet/minecraft/core/Direction;)V", at = @At("HEAD"), remap = false)
    private void btcf$before(Level level, BlockPos pos, int chance, net.minecraft.util.RandomSource random, int age, net.minecraft.core.Direction face, CallbackInfo ci) {
        btcf$burning.set(level.getBlockState(pos));
    }

    @Inject(method = "tryCatchFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ILnet/minecraft/util/RandomSource;ILnet/minecraft/core/Direction;)V", at = @At("RETURN"), remap = false)
    private void btcf$after(Level level, BlockPos pos, int chance, net.minecraft.util.RandomSource random, int age, net.minecraft.core.Direction face, CallbackInfo ci) {
        BlockState before = btcf$burning.get();
        btcf$burning.remove();
        if (before != null && !level.getBlockState(pos).is(before.getBlock())) FireReplacements.apply(level, pos, before);
    }

    @Redirect(method = "getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelReader;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean btcf$ashBurns(LevelReader level, BlockPos pos) {
        return level.isEmptyBlock(pos) || level.getBlockState(pos).getBlock() instanceof io.github.neworangecatfish.btcf.log.AshCoverBlock;
    }
}
