package io.github.neworangecatfish.btcf.worldgen_gate;

import com.mojang.serialization.Codec;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement filter {@code btcf:dragon_defeated}: a placed feature only generates once the Ender Dragon has been killed
 * in this world ({@link WorldProgressData#dragonDefeated}). The tech tree data pack appends it to the Ice and Fire dragon
 * roosts and caves, so no dragon lair generates before the End is won. Chunks that already generated stay as they are.
 */
public final class DragonDefeatedFilter extends PlacementFilter {
    public static final DragonDefeatedFilter INSTANCE = new DragonDefeatedFilter();
    public static final Codec<DragonDefeatedFilter> CODEC = Codec.unit(() -> INSTANCE);
    /** Test seam: lets a unit test or GameTest decide without a server. Null means ask the world. */
    public static volatile Boolean forced;

    private DragonDefeatedFilter() {}

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        return defeated(ctx.getLevel().getLevel());
    }

    public static boolean defeated(ServerLevel level) {
        Boolean f = forced;
        if (f != null) return f;
        return WorldProgressData.get(level.getServer()).dragonDefeated;
    }

    @Override
    public PlacementModifierType<?> type() {
        return Registration.TYPE.get();
    }
}
