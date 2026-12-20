package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * BTW furnace change: smelting takes 200 << shift ticks (BTW 400 << shift, halved on purpose). Recipes of this mod carry their own shifted time
 * from the recipe generator (bricks 800, ore chunks 1600; BTW had twice that); this lifts the vanilla-namespace smelting recipes that are
 * still at the vanilla default of 200 to 400 (shift 0). Targets the constructor, so no method names are needed and no
 * refmap is involved.
 */
@Mixin(AbstractCookingRecipe.class)
public abstract class AbstractCookingRecipeMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static int btcf$btwFurnaceTime(int cookingTime, RecipeType<?> type, ResourceLocation id, String group,
                                           CookingBookCategory category, Ingredient ingredient, ItemStack result,
                                           float experience, int cookingTimeAgain) {
        if (type == RecipeType.SMELTING && "minecraft".equals(id.getNamespace()) && cookingTime == 200) {
            return HeatMath.furnaceCookTime(0);
        }
        return cookingTime;
    }
}
