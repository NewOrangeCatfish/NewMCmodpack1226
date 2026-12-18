package io.github.neworangecatfish.btcf.heat.recipe;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** A kiln recipe: a block above the kiln is cooked into items. {@code multiplier} scales the cook time (clay 4, ore 8, default 1). */
public record KilnRecipe(Predicate<BlockState> input, int multiplier, List<ItemStack> outputs) {
    public List<ItemStack> copyOutputs() { return outputs.stream().map(ItemStack::copy).toList(); }
}
