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
    /** Blocks a block dispenser never takes back (bedrock like blocks, cement). */
    public static final TagKey<Block> DISPENSER_KEEPS = block("block_dispenser_keeps");
    /** Blocks that vanish when a dispenser takes them instead of becoming items (lava pillow). */
    public static final TagKey<Block> DISPENSER_DESTROYS = block("block_dispenser_destroys");
    /** Items a block dispenser throws (or shoots) through the vanilla dispenser behaviour. */
    public static final TagKey<net.minecraft.world.item.Item> DISPENSER_THROWS = net.minecraft.tags.ItemTags.create(
            new net.minecraft.resources.ResourceLocation(io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID, "block_dispenser_throws"));
    /** Blocks that never trigger a buddy block when they change next to it. */
    public static final TagKey<Block> BUDDY_IGNORES = block("buddy_ignores");
    /** Blocks a turntable never rotates and never passes rotation through. */
    public static final TagKey<Block> TURNTABLE_IGNORES = block("turntable_ignores");
    /** Blocks that pass a turn on to the block above them (BTW canTransmitRotationVerticallyOnTurntable). */
    public static final TagKey<Block> TURNTABLE_TRANSMITS_UP = block("turntable_transmits_vertically");
    /** Blocks that are not solid cubes but still swing what hangs on their sides. Solid cubes always do. */
    public static final TagKey<Block> TURNTABLE_TRANSMITS_SIDEWAYS = block("turntable_transmits_horizontally");
    /** Solid blocks that do not pass a turn on upwards. */
    public static final TagKey<Block> TURNTABLE_STOPS_HERE = block("turntable_stops_here");
    /** Extra blocks that swing around a turned block like a wall torch does (BTW canRotateAroundBlockOnTurntableToFacing). */
    public static final TagKey<Block> TURNTABLE_SWINGS = block("turntable_swings_around");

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
