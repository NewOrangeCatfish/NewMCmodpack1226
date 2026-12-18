package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;

/** Registry names of the worldgen port. Kept apart from {@link BtcfWorldgen} so unit tests can read them without a game bootstrap. */
public final class WorldgenIds {
    public static final ResourceLocation DEEP_STRATA_STONE = new ResourceLocation(BtcfInfo.MOD_ID, "deep_strata_stone");
    public static final ResourceLocation STRATA_FEATURE = new ResourceLocation(BtcfInfo.MOD_ID, "strata");
    public static final ResourceLocation EXPOSED_ORE_FEATURE = new ResourceLocation(BtcfInfo.MOD_ID, "exposed_ore");

    private WorldgenIds() {}
}
