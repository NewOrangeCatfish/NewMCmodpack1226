package io.github.neworangecatfish.btcf.snow;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Snow rework on top of vanilla snow layers, without a mixin: snow piles up to 7 layers (the vanilla gamerule is raised
 * from its default 1), walking in deep snow is slower, and a shovel takes one layer off at a time.
 */
public final class SnowEvents {
    /** The accumulation height is only raised while it still holds the vanilla default, so a player's own value stays. */
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        GameRules.IntegerValue rule = event.getServer().getGameRules().getRule(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT);
        if (rule.get() == 1) rule.set(SnowRules.MAX_LAYERS, event.getServer());
    }

    @SubscribeEvent
    public void onTick(LivingEvent.LivingTickEvent event) {
        var e = event.getEntity();
        if (!e.onGround() || e.isSpectator()) return;
        BlockState s = e.level().getBlockState(e.blockPosition());
        if (!s.is(Blocks.SNOW)) return;
        double f = SnowRules.slowdown(s.getValue(SnowLayerBlock.LAYERS));
        if (f < 1.0) {
            var v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * f, v.y, v.z * f);
        }
    }

    /** A shovel on snow removes one layer and throws a snowball (BTW convertBlock). */
    @SubscribeEvent
    public void onShovel(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ShovelItem)) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState s = level.getBlockState(pos);
        if (!s.is(Blocks.SNOW)) return;
        if (!level.isClientSide) {
            int layers = s.getValue(SnowLayerBlock.LAYERS);
            if (layers > 1) level.setBlockAndUpdate(pos, s.setValue(SnowLayerBlock.LAYERS, layers - 1));
            else level.removeBlock(pos, false);
            ItemEntity ie = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, new ItemStack(Items.SNOWBALL));
            ie.setDefaultPickUpDelay();
            level.addFreshEntity(ie);
            level.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide));
    }
}
