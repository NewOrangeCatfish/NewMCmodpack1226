package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The vanilla potato item plants BTW's potato crop ({@code btcf:potato_crop}, one growth step a day like the carrot) on
 * btcf farmland and planters. Vanilla farmland is not made any more, so the vanilla potato block has no soil to stand on.
 */
public final class PotatoPlanting {
    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        if (!stack.is(Items.POTATO) || event.getFace() != Direction.UP) return;
        if (!BuildPermission.mayUse(event.getEntity(), event.getPos(), event.getFace(), stack)) return;
        var level = event.getLevel();
        BlockPos soilPos = event.getPos();
        BlockPos cropPos = soilPos.above();
        BlockState crop = BtcfBlocks.get("potato_crop").defaultBlockState();
        if (!CropSoil.canHoldCrops(level.getBlockState(soilPos)) || !level.getBlockState(cropPos).isAir() || !crop.canSurvive(level, cropPos)) return;
        if (!level.isClientSide) {
            level.setBlock(cropPos, crop, 3);
            level.playSound(null, cropPos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!event.getEntity().getAbilities().instabuild) stack.shrink(1);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
