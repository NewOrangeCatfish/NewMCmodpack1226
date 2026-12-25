package io.github.neworangecatfish.btcf.worldgen;

import com.mojang.serialization.Codec;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Lets a placed feature through only while Nightmare Mode ({@code nightmare.enabled}) is on. */
public class NightmareEnabledFilter extends PlacementFilter {
    public static final NightmareEnabledFilter INSTANCE = new NightmareEnabledFilter();
    public static final Codec<NightmareEnabledFilter> CODEC = Codec.unit(() -> INSTANCE);
    public static PlacementModifierType<NightmareEnabledFilter> TYPE;

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        return NightmareState.enabled();
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
