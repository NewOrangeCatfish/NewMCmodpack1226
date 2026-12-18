package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.recipe.VesselMatch;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crucible. Normal fire: crucible recipes only (BTW defines none). Stoked fire: stoked crucible recipes, or destroys
 * ONE item of the first stack flagged "incinerated in crucible", or explodes when it holds an explosive.
 * (data/machines.json "crucible")
 */
public class CrucibleBlockEntity extends VesselBlockEntity {
    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(HeatRegistry.CRUCIBLE_BE.get(), pos, state);
    }

    @Override public boolean isCrucible() { return true; }

    private int incinerableSlot() {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = items.get(i);
            if (!s.isEmpty() && s.is(HeatTags.INCINERATED_IN_CRUCIBLE)) return i;
        }
        return -1;
    }

    @Override
    protected boolean canCook(ServerLevel level, boolean stoked) {
        if (!stoked) {
            Optional<VesselMatch> r = findRecipe(BulkSystem.CRUCIBLE);
            return r.isPresent() && outputsFit(r.get().outputs());
        }
        Optional<VesselMatch> r = findRecipe(BulkSystem.STOKED_CRUCIBLE);
        if (r.isPresent()) return outputsFit(r.get().outputs());
        return hasExplosives() || incinerableSlot() >= 0;
    }

    @Override
    protected void completeCook(ServerLevel level, BlockPos pos, boolean stoked) {
        if (!stoked) {
            findRecipe(BulkSystem.CRUCIBLE).ifPresent(r -> {
                if (outputsFit(r.outputs()) && r.consume(items)) insertOutputs(r.outputs());
            });
            setChanged();
            return;
        }
        Optional<VesselMatch> r = findRecipe(BulkSystem.STOKED_CRUCIBLE);
        if (r.isPresent()) {
            if (outputsFit(r.get().outputs()) && r.get().consume(items)) insertOutputs(r.get().outputs());
        } else if (hasExplosives()) {
            explode(level, pos);
            return;
        } else {
            int slot = incinerableSlot();
            if (slot >= 0) items.get(slot).shrink(1);
        }
        setChanged();
    }
}
