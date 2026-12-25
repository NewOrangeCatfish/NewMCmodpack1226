package io.github.neworangecatfish.btcf.worldgen_gate;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement modifier {@code btcf:dragon_defeated}: lets a placed feature through only once the Ender Dragon has been killed
 * ({@link DragonGate}). The tech tree data pack puts it first in the Ice and Fire spawn features (death worm, hippocampus, sea
 * serpent, stymphalian bird, wandering cyclops, dragon skeletons) so none of their creatures appear before the End is won.
 */
public final class DragonDefeatedFilter extends PlacementFilter {
    public static final DragonDefeatedFilter INSTANCE = new DragonDefeatedFilter();
    public static final Codec<DragonDefeatedFilter> CODEC = Codec.unit(() -> INSTANCE);

    private DragonDefeatedFilter() {}

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return DragonGate.defeated();
    }

    @Override
    public PlacementModifierType<?> type() {
        return Registration.FILTER_TYPE.get();
    }
}
