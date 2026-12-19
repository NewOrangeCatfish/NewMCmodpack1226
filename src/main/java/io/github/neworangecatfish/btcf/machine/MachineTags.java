package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.block.Block;

/** Tags and data driven keys read by the machines. All of them can be changed by a datapack. */
public final class MachineTags {
    private MachineTags() {
    }

    /** Blocks that destroy a saw that cuts them. */
    public static final TagKey<Block> BREAKS_SAW = block("breaks_saw");
    /** Blocks that simply break and drop their loot when sawed (no recipe needed). */
    public static final TagKey<Block> SAW_DROPS_AS_ITEM = block("saw_drops_as_item");
    /** Blocks a powered block dispenser picks up when it loses redstone power. */
    public static final TagKey<Block> DISPENSER_COLLECTS = block("block_dispenser_collects");
    /** Blocks that never trigger a buddy block when they change next to it. */
    public static final TagKey<Block> BUDDY_IGNORES = block("buddy_ignores");
    /** Blocks a turntable never rotates and never passes rotation through. */
    public static final TagKey<Block> TURNTABLE_IGNORES = block("turntable_ignores");

    public static final ResourceKey<DamageType> SAW_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "saw"));

    /** The damage type BTW uses when a saw cuts a mob on a chopping block (defined by the mobs port, head drops key on it). */
    public static final ResourceKey<DamageType> CHOPPING_BLOCK_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "chopping_block"));
    /** The clean and the dirty chopping block (BTW aestheticOpaque 13 and 12). */
    public static final TagKey<Block> CHOPPING_BLOCK_CLEAN = block("saw_chopping_block_clean");
    public static final TagKey<Block> CHOPPING_BLOCK_DIRTY = block("saw_chopping_block_dirty");

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, name));
    }
}
