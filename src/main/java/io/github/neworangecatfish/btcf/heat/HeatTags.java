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
    /** Items a stoked crucible destroys, one per cook, on top of food and burnable blocks (see CrucibleBlockEntity). */
    public static final TagKey<Item> INCINERATED_IN_CRUCIBLE = item("incinerated_in_crucible");
    /** Never destroyed, although it is food or burns: BTW's golden apple and wooden devices, and the golden carrot (inferred). */
    public static final TagKey<Item> NOT_INCINERATED_IN_CRUCIBLE = item("not_incinerated_in_crucible");
    /** Dung: a cauldron holding dung turns food foul. */
    public static final TagKey<Item> DUNG = item("dung");
    /** Foods that never turn foul (mushrooms). */
    public static final TagKey<Item> NEVER_FOUL = item("never_foul");
    public static final TagKey<Block> LOOSE_KILN_BRICKS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(BtcfInfo.MOD_ID, "loose_kiln_bricks"));
    public static final TagKey<Block> KILN_WALLS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(BtcfInfo.MOD_ID, "kiln_walls"));
}
