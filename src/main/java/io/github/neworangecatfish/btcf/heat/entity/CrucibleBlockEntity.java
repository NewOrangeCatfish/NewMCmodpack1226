package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.recipe.VesselMatch;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crucible. Normal fire: crucible recipes only (BTW defines none). Stoked fire: explodes when it holds an explosive, else
 * destroys ONE item of the first stack BTW marks "incinerated in crucible", else runs the stoked crucible recipes.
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
            if (!s.isEmpty() && destroys(s)) return i;
        }
        return -1;
    }

    /** BTW isIncineratedInCrucible: every food, every block fire can burn, and the flagged items. */
    public boolean destroys(ItemStack s) {
        if (s.is(HeatTags.NOT_INCINERATED_IN_CRUCIBLE)) return false;
        if (s.is(HeatTags.INCINERATED_IN_CRUCIBLE) || s.getItem().isEdible()) return true;
        return level != null && s.getItem() instanceof BlockItem block
                && block.getBlock().defaultBlockState().getFlammability(level, worldPosition, Direction.UP) > 0;
    }

    @Override
    protected boolean canCook(ServerLevel level, boolean stoked) {
        if (!stoked) {
            Optional<VesselMatch> r = findRecipe(BulkSystem.CRUCIBLE);
            return r.isPresent();
        }
        return hasExplosives() || incinerableSlot() >= 0 || findRecipe(BulkSystem.STOKED_CRUCIBLE).isPresent();
    }

    @Override
    protected void completeCook(ServerLevel level, BlockPos pos, boolean stoked) {
        if (!stoked) {
            findRecipe(BulkSystem.CRUCIBLE).ifPresent(r -> {
                if (r.consume(items)) insertOutputs(r.outputs());
            });
            setChanged();
            return;
        }
        if (hasExplosives()) {
            explode(level, pos);
            return;
        }
        int slot = incinerableSlot(); // BTW: what stoked fire destroys goes first, one at a time
        if (slot >= 0) items.get(slot).shrink(1);
        else findRecipe(BulkSystem.STOKED_CRUCIBLE).ifPresent(r -> {
            if (r.consume(items)) insertOutputs(r.outputs());
        });
        setChanged();
    }
}
