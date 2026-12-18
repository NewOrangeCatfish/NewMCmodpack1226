package io.github.neworangecatfish.btcf.heat.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** A recipe the vessel found: what it makes and how to take its inputs. Wraps both the in-code lists and the data-driven recipe types. */
public interface VesselMatch {
    List<ItemStack> outputs();

    /** Removes the inputs from the slot list. False (nothing changed) when they are not there any more. */
    boolean consume(List<ItemStack> contents);
}
