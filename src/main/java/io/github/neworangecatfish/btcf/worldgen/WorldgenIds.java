package io.github.neworangecatfish.btcf.worldgen;

import java.util.List;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;

/** Registry names of the worldgen port. Kept apart from {@link BtcfWorldgen} so unit tests can read them without a game bootstrap. */
public final class WorldgenIds {
    public static final ResourceLocation DEEP_STRATA_STONE = new ResourceLocation(BtcfInfo.MOD_ID, "deep_strata_stone");
    public static final ResourceLocation STRATA_FEATURE = new ResourceLocation(BtcfInfo.MOD_ID, "strata");
    public static final ResourceLocation EXPOSED_ORE_FEATURE = new ResourceLocation(BtcfInfo.MOD_ID, "exposed_ore");

    /** Ores that get a third-layer variant, in the order of tools/gen_strata_data.py. */
    public static final List<String> DEEP_ORES = List.of("coal", "copper", "iron", "gold", "redstone", "lapis", "diamond", "emerald");

    public static ResourceLocation deepOre(String ore) {
        return new ResourceLocation(BtcfInfo.MOD_ID, "deep_strata_" + ore + "_ore");
    }

    private WorldgenIds() {}
}
