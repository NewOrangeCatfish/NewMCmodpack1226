package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.AnvilFall;
import io.github.neworangecatfish.btcf.farm.GourdBlock;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW flowers and unlit torches can be crushed by a falling block (canBeCrushedByFallingEntity): they break and drop before the block lands. */
@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin {
    /** Fall distance seen at the start of the last tick (the move of the landing tick resets it). */
    @Unique
    private float btcf$lastFall;

    @Shadow
    private BlockState blockState;

    @Shadow
    private boolean cancelDrop;

    /**
     * Owner's rule: anvils fall as in vanilla, but a fall wears them more. Vanilla rolls 5 % per block fallen (nothing for
     * one block); this rolls {@link AnvilFall#chance}. Returning false then skips vanilla's own roll. Other blocks in the
     * anvil tag keep vanilla's.
     */
    @Redirect(method = "causeFallDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean btcf$anvilFall(BlockState state, TagKey<Block> tag, float fallDistance, float multiplier, DamageSource source) {
        if (!state.is(Blocks.ANVIL) && !state.is(Blocks.CHIPPED_ANVIL) && !state.is(Blocks.DAMAGED_ANVIL)) {
            return state.is(tag);
        }
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        if (self.level() instanceof ServerLevel level && level.random.nextFloat() < AnvilFall.chance(fallDistance)) {
            BlockState worn = AnvilBlock.damage(state);
            if (worn != null) {
                blockState = worn;
            } else {
                cancelDrop = true;
                if (self.dropItem && level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                    // what a broken anvil gives when mined: its loot table (metal fragments)
                    Block.getDrops(state, level, self.blockPosition(), null).forEach(self::spawnAtLocation);
                }
            }
        }
        return false;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void btcf$rememberFall(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        if (self.fallDistance > 0) btcf$lastFall = self.fallDistance;
    }

    /** A landed vanilla melon follows the BTW gourd rule (damage under it, bursts into mashed melon after a long fall). */
    @Inject(method = "tick", at = @At("TAIL"))
    private void btcf$melonLanded(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        Level level = self.level();
        if (level.isClientSide || !self.isRemoved() || btcf$lastFall <= 0 || !self.getBlockState().is(Blocks.MELON)) return;
        BlockPos pos = self.blockPosition();
        if (level.getBlockState(pos).is(Blocks.MELON)) {
            GourdBlock.landed(level, pos, btcf$lastFall, GourdBlock.MELON_DAMAGE, BtcfItems.get("mashed_melon"), 2, false);
        }
        btcf$lastFall = 0;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void btcf$crushFlowers(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        Level level = self.level();
        if (level.isClientSide) return;
        BlockPos pos = self.blockPosition();
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.SMALL_FLOWERS) || io.github.neworangecatfish.btcf.torch.TorchPairs.isUnlit(s)) level.destroyBlock(pos, true);
    }
}
