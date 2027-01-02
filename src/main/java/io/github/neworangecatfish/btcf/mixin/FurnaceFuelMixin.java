package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW CE furnace (CC BY 4.0, rules only): fuel in the fuel slot burns as soon as the last piece is used up, whether or not
 * there is anything to smelt. The plain furnace only; BTW has no blast furnace or smoker.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceFuelMixin {
    @Shadow
    int litTime;
    @Shadow
    int litDuration;
    @Shadow
    protected NonNullList<ItemStack> items;

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void btcf$burnWithNothingToCook(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        if (be.getType() != BlockEntityType.FURNACE) return;
        FurnaceFuelMixin self = (FurnaceFuelMixin) (Object) be;
        if (self.litTime > 0) return;
        ItemStack fuel = self.items.get(1);
        int burn = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
        if (burn <= 0) return;
        self.litTime = burn;
        self.litDuration = burn;
        if (fuel.hasCraftingRemainingItem()) {
            ItemStack left = fuel.getCraftingRemainingItem();
            fuel.shrink(1);
            if (fuel.isEmpty()) self.items.set(1, left);
        } else {
            fuel.shrink(1);
        }
        BlockState now = level.getBlockState(pos);
        if (now.hasProperty(AbstractFurnaceBlock.LIT)) level.setBlock(pos, now.setValue(AbstractFurnaceBlock.LIT, true), 3);
        be.setChanged();
    }
}
