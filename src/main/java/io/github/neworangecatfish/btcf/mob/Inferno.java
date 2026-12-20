package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import io.github.neworangecatfish.btcf.nightmare.SkeletonVariants;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode "Inferno" (the add-on's melted skeleton, 1.1.6 by elmi2305, MIT; new code): what a zombie turns into when it
 * dies in lava. Health 18, speed 0.2, follow range 20, ignores fire, sets one in two attackers alight (rules in
 * {@link SkeletonVariants}; the variant tag {@code btcf_nm_variant} makes it a melted skeleton for them). Never spawns by itself.
 */
public class Inferno extends Skeleton {
    public Inferno(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
        SkeletonVariants.set(this, SkeletonVariant.MELTED);
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }
}
