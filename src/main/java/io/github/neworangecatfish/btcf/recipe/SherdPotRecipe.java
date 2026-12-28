package io.github.neworangecatfish.btcf.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.DecoratedPotRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Vanilla's decorated pot recipe, only with at least one sherd. Four bare bricks are BTW's loose brick slab, so the plain
 * pot has a grid of its own (data/recipes_extra/btcf/decorated_pot_plain.json).
 */
public final class SherdPotRecipe extends DecoratedPotRecipe {
    public SherdPotRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        if (!super.matches(c, level)) {
            return false;
        }
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (c.getItem(i).is(ItemTags.DECORATED_POT_SHERDS)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.SHERD_POT;
    }
}
