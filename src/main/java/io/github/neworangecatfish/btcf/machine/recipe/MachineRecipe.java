package io.github.neworangecatfish.btcf.machine.recipe;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One data-driven recipe for a powered machine. A single class serves all five kinds; the kind decides which fields
 * count. JSON formats are documented in {@code docs/threads/port-machines.md}.
 *
 * <ul>
 *   <li>millstone: {@code inputs[0]} (one item) gives {@code results}.</li>
 *   <li>saw: block {@code block} (id or #tag) turns into {@code results}.</li>
 *   <li>turntable: block {@code block} becomes {@code outputBlock} after {@code rotations}, ejecting {@code secondary}.</li>
 *   <li>hopper filter: item {@code inputs[0]} dropped on a hopper holding {@code filter}: {@code results} stay in the
 *       hopper, {@code secondary} falls through. {@code souls} marks the soul sand rules.</li>
 *   <li>piston packing: loose items {@code inputs} (with {@code inputCounts}) become block {@code outputBlock} plus
 *       {@code secondary}.</li>
 * </ul>
 */
public class MachineRecipe implements Recipe<Container> {
    public final ResourceLocation id;
    public final MachineRecipeKind kind;
    public final List<Ingredient> inputs;
    public final List<Integer> inputCounts;
    public final Ingredient filter;
    public final String block;
    public final String outputBlock;
    public final List<ItemStack> results;
    public final List<ItemStack> secondary;
    public final int rotations;
    public final boolean souls;

    public MachineRecipe(ResourceLocation id, MachineRecipeKind kind, List<Ingredient> inputs, List<Integer> inputCounts,
            Ingredient filter, String block, String outputBlock, List<ItemStack> results, List<ItemStack> secondary,
            int rotations, boolean souls) {
        this.id = id;
        this.kind = kind;
        this.inputs = inputs;
        this.inputCounts = inputCounts;
        this.filter = filter;
        this.block = block;
        this.outputBlock = outputBlock;
        this.results = results;
        this.secondary = secondary;
        this.rotations = rotations;
        this.souls = souls;
    }

    /** True if {@code state} is the block this recipe is keyed on (saw, turntable). */
    public boolean matchesBlock(BlockState state) {
        if (block == null || block.isEmpty()) {
            return false;
        }
        if (block.startsWith("#")) {
            return state.is(TagKey.create(Registries.BLOCK, new ResourceLocation(block.substring(1))));
        }
        return ForgeRegistries.BLOCKS.getKey(state.getBlock()).equals(new ResourceLocation(block));
    }

    /** The output block of turntable and packing recipes, or null if the id is unknown. */
    public Block outputBlockOrNull() {
        if (outputBlock == null || outputBlock.isEmpty()) {
            return null;
        }
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(outputBlock));
        return b == null || b == net.minecraft.world.level.block.Blocks.AIR ? null : b;
    }

    public boolean inputMatches(int index, ItemStack stack) {
        return index < inputs.size() && inputs.get(index).test(stack);
    }

    @Override
    public boolean matches(Container container, Level level) {
        return false; // machines look recipes up through MachineRecipes, not through a crafting container
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess access) {
        return getResultItem(access);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return results.isEmpty() ? ItemStack.EMPTY : results.get(0).copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true; // keeps these out of the recipe book
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MachineRegistry.serializer(kind);
    }

    @Override
    public RecipeType<?> getType() {
        return MachineRegistry.recipeType(kind);
    }
}
