package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's abandoned structures near the world spawn (CE 3.1.1, HardcoreSpawnUtils): empty villages, looted desert and jungle
 * temples and already carved pumpkins. Since BTW 3.0.0 only Hostile has them ({@code ShouldStructuresBeAbandoned}), with
 * the radii scaled by {@code AbandonedStructureRangeMultiplier}. Only chunks generated from now on are affected.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class Abandonment {
    public static final double ABANDONED_VILLAGE_RADIUS = 2250;
    public static final double PARTIALLY_ABANDONED_VILLAGE_RADIUS = 3000;
    public static final double LOOTED_TEMPLE_RADIUS = 2000;
    public static final double CARVED_PUMPKIN_RADIUS = 2500;
    public static final double LARGE_BIOME_MULTIPLIER = 4;

    public static final int LIVED_IN = 0;
    public static final int PARTLY_ABANDONED = 1;
    public static final int ABANDONED = 2;

    /** The world mode's range multiplier, 0 when it has no abandoned structures. Cached: worldgen threads can't read the save. */
    private static volatile double modeMultiplier;

    private Abandonment() {}

    public static void update(DifficultyMode mode) {
        modeMultiplier = multiplierOf(mode);
    }

    public static double multiplierOf(DifficultyMode mode) {
        return mode.getBool(DifficultyMode.SHOULD_STRUCTURES_BE_ABANDONED)
                ? mode.getDouble(DifficultyMode.ABANDONED_STRUCTURE_RANGE_MULTIPLIER) : 0;
    }

    public static boolean within(double dx, double dz, double radius) {
        return dx * dx + dz * dz < radius * radius;
    }

    public static int villageLevel(double dx, double dz, double multiplier) {
        if (within(dx, dz, ABANDONED_VILLAGE_RADIUS * multiplier)) return ABANDONED;
        if (within(dx, dz, PARTIALLY_ABANDONED_VILLAGE_RADIUS * multiplier)) return PARTLY_ABANDONED;
        return LIVED_IN;
    }

    private static double multiplier(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return 0;
        double m = modeMultiplier;
        if (m > 0 && BtcfConfig.increaseLargeBiomeHcs() && HardcoreSpawn.isLargeBiomes(level)) m *= LARGE_BIOME_MULTIPLIER;
        return m;
    }

    public static int villageLevel(WorldGenLevel level, BlockPos center) {
        ServerLevel server = level.getLevel();
        BlockPos spawn = server.getSharedSpawnPos();
        return villageLevel(center.getX() - spawn.getX(), center.getZ() - spawn.getZ(), multiplier(server));
    }

    private static boolean near(WorldGenLevel level, BlockPos at, double radius) {
        ServerLevel server = level.getLevel();
        BlockPos spawn = server.getSharedSpawnPos();
        return within(at.getX() - spawn.getX(), at.getZ() - spawn.getZ(), radius * multiplier(server));
    }

    public static boolean isLootedTemple(WorldGenLevel level, BlockPos center) {
        return near(level, center, LOOTED_TEMPLE_RADIUS);
    }

    /** What a worldgen pumpkin patch places here: near the spawn somebody already carved them. */
    public static BlockState pumpkin(WorldGenLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (!state.is(Blocks.PUMPKIN) || !near(level, pos, CARVED_PUMPKIN_RADIUS)) return state;
        return BtcfBlocks.get("carved_pumpkin").defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
    }

    // Both events come before a world's first chunks: a new world picks its spawn, an old one loads its overworld.

    @SubscribeEvent
    public static void onSpawnChosen(LevelEvent.CreateSpawnPosition e) {
        refresh(e.getLevel());
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load e) {
        refresh(e.getLevel());
    }

    private static void refresh(net.minecraft.world.level.LevelAccessor level) {
        if (level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD) {
            update(DifficultyData.current(server.getServer()));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        modeMultiplier = 0;
    }
}
