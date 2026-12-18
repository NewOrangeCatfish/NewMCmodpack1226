package io.github.neworangecatfish.btcf.heat;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Tags the heat machines read. Their contents are data (src/main/resources/data/btcf/tags). */
public final class HeatTags {
    private HeatTags() {}

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, name));
    }

    /** Items a tipped vessel keeps inside (fired bricks). */
    public static final TagKey<Item> VESSEL_KEEPS = item("vessel_keeps");
    /** Items a stoked crucible destroys, one per cook. */
    public static final TagKey<Item> INCINERATED_IN_CRUCIBLE = item("incinerated_in_crucible");
    /** Dung: a cauldron holding dung turns food foul. */
    public static final TagKey<Item> DUNG = item("dung");
    /** Foods that never turn foul (mushrooms). */
    public static final TagKey<Item> NEVER_FOUL = item("never_foul");
    /** Furnace recipe inputs with cook time shift 2 (unfired bricks). */
    public static final TagKey<Item> OVEN_SHIFT_2 = item("oven_shift_2");
    /** Furnace recipe inputs with cook time shift 3 (ore chunks). */
    public static final TagKey<Item> OVEN_SHIFT_3 = item("oven_shift_3");

    public static final TagKey<Block> LOOSE_KILN_BRICKS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(BtcfInfo.MOD_ID, "loose_kiln_bricks"));
    public static final TagKey<Block> KILN_WALLS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(BtcfInfo.MOD_ID, "kiln_walls"));

    /** Cook time shift of a furnace input: 2 bricks, 3 ore chunks, 0 default. */
    public static int ovenShift(net.minecraft.world.item.ItemStack stack) {
        if (stack.is(OVEN_SHIFT_3)) return 3;
        if (stack.is(OVEN_SHIFT_2)) return 2;
        return 0;
    }
}
