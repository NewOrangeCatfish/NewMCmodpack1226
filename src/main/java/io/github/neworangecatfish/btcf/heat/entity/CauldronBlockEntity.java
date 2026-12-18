package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.recipe.VesselMatch;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Cauldron. Normal fire: runs the cauldron recipes, or cooks ONE uncooked food item into its cooked form, or, with
 * dung inside, turns every non-foul food stack foul. Stoked fire: runs the stoked cauldron recipes, or explodes when
 * it holds an explosive. (data/machines.json "cauldron")
 */
public class CauldronBlockEntity extends VesselBlockEntity {
    public CauldronBlockEntity(BlockPos pos, BlockState state) {
        super(HeatRegistry.CAULDRON_BE.get(), pos, state);
    }

    @Override public boolean isCrucible() { return false; }

    private static boolean isFood(ItemStack s) {
        return !s.isEmpty() && s.getItem().isEdible();
    }

    /** Index of the first slot (0..26) with a food that has a smelting recipe giving food, or -1. */
    private int uncookedFoodSlot(ServerLevel level) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = items.get(i);
            if (!isFood(s)) continue;
            Optional<ItemStack> res = HeatRecipes.findSmelting(level, s);
            if (res.isPresent() && isFood(res.get())) return i;
        }
        return -1;
    }

    private boolean hasDung() {
        for (ItemStack s : items) if (s.is(HeatTags.DUNG)) return true;
        return false;
    }

    private static Item foulFood() {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "foul_food"));
        return (i == null || i == Items.AIR) ? null : i;
    }

    private boolean hasTaintableFood() {
        if (foulFood() == null) return false;
        for (ItemStack s : items) if (isFood(s) && !s.is(HeatTags.NEVER_FOUL) && s.getItem() != foulFood()) return true;
        return false;
    }

    @Override
    protected boolean canCook(ServerLevel level, boolean stoked) {
        if (stoked) {
            Optional<VesselMatch> r = findRecipe(BulkSystem.STOKED_CAULDRON);
            if (r.isPresent()) return outputsFit(r.get().outputs());
            return hasExplosives();
        }
        Optional<VesselMatch> r = findRecipe(BulkSystem.CAULDRON);
        if (r.isPresent()) return outputsFit(r.get().outputs());
        if (uncookedFoodSlot(level) >= 0) return true;
        return hasDung() && hasTaintableFood();
    }

    @Override
    protected void completeCook(ServerLevel level, BlockPos pos, boolean stoked) {
        if (stoked) {
            Optional<VesselMatch> r = findRecipe(BulkSystem.STOKED_CAULDRON);
            if (r.isPresent()) {
                if (outputsFit(r.get().outputs()) && r.get().consume(items)) insertOutputs(r.get().outputs());
            } else if (hasExplosives()) {
                explode(level, pos);
            }
            setChanged();
            return;
        }
        Optional<VesselMatch> r = findRecipe(BulkSystem.CAULDRON);
        if (r.isPresent()) {
            if (outputsFit(r.get().outputs()) && r.get().consume(items)) insertOutputs(r.get().outputs());
        } else {
            int slot = uncookedFoodSlot(level);
            if (slot >= 0) {
                ItemStack in = items.get(slot);
                ItemStack out = HeatRecipes.findSmelting(level, in).orElse(ItemStack.EMPTY);
                if (!out.isEmpty()) {
                    in.shrink(1);
                    insertOutputs(List.of(out));
                }
            } else if (hasDung() && foulFood() != null) {
                for (int i = 0; i < SLOTS; i++) {
                    ItemStack s = items.get(i);
                    if (isFood(s) && !s.is(HeatTags.NEVER_FOUL) && s.getItem() != foulFood()) {
                        items.set(i, new ItemStack(foulFood(), s.getCount()));
                    }
                }
            }
        }
        setChanged();
    }
}
