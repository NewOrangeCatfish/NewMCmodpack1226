package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lighting unlit torches with a fire starter (BTW setOnFireDirectly, here flint and steel or a fire charge). */
public final class TorchEvents {
    @SubscribeEvent
    public void onLight(PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE)) return;
        var level = event.getLevel();
        var pos = event.getPos();
        if (!TorchPairs.isUnlit(level.getBlockState(pos))) return;
        if (!BuildPermission.mayUse(event.getEntity(), pos, event.getFace(), stack)) return;
        if (!level.isClientSide) {
            TorchPairs.ignite(level, pos);
            level.playSound(null, pos, SoundEvents.GHAST_SHOOT, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.4F + 0.8F);
            if (stack.is(Items.FLINT_AND_STEEL)) stack.hurtAndBreak(1, event.getEntity(), p -> p.broadcastBreakEvent(event.getHand()));
            else if (!event.getEntity().getAbilities().instabuild) stack.shrink(1);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
