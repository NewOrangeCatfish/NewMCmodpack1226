package io.github.neworangecatfish.btcf.worldgen;

import com.mojang.serialization.Codec;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Lets a placed feature through only while the Mobs Enhancement Addon rules ({@code mea.enabled}) are on. */
public class MeaEnabledFilter extends PlacementFilter {
    public static final MeaEnabledFilter INSTANCE = new MeaEnabledFilter();
    public static final Codec<MeaEnabledFilter> CODEC = Codec.unit(() -> INSTANCE);
    public static PlacementModifierType<MeaEnabledFilter> TYPE;

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        return MeaState.enabled();
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
