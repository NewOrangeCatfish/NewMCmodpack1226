package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.fx.BtcfFx;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BTW BucketItemWater: water poured where it boils away (the Nether) goes up in white clouds (effect 2278), not in vanilla's black
 * smoke. Both names are Forge's own (not renamed in the built jar), hence remap = false.
 */
@Mixin(BucketItem.class)
public abstract class BucketVaporizeMixin {
    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/FluidType;onVaporize(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraftforge/fluids/FluidStack;)V"),
            cancellable = true, remap = false)
    private void btcf$whiteClouds(Player player, Level level, BlockPos pos, BlockHitResult hit, ItemStack container, CallbackInfoReturnable<Boolean> cir) {
        if (!((BucketItem) (Object) this).getFluid().is(FluidTags.WATER)) return;
        BtcfFx.play(level, BtcfFx.WATER_EVAPORATION, pos, 0); // does nothing on the client; the server tells everyone near
        cir.setReturnValue(true);
    }
}
