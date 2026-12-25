package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mob.BtwDrops;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shearing a sheep, by hand or by any machine that asks Forge, gives BTW wool pieces instead of wool blocks. */
@Mixin(Sheep.class)
public abstract class SheepShearMixin {
    @Inject(method = "onSheared", at = @At("RETURN"), cancellable = true, remap = false)
    private void btcf$woolPieces(@Nullable Player player, ItemStack tool, Level world, BlockPos pos, int fortune,
            CallbackInfoReturnable<List<ItemStack>> cir) {
        Sheep sheep = (Sheep) (Object) this;
        if (cir.getReturnValue() == null || cir.getReturnValue().isEmpty()) return;
        int n = BtwDrops.shearCount(sheep.getRandom()::nextInt, fortune);
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(new ItemStack(BtwDrops.woolPiece(sheep.getColor())));
        cir.setReturnValue(out);
    }
}
