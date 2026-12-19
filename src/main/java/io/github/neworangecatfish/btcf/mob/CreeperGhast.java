package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/**
 * Nightmare Mode Creeper Ghast (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a ghast with a creeper face that
 * only spawns during an eclipse, in the overworld as well as the Nether. It acts as any ghast, so the stage scaling and
 * the rage rule apply to it too.
 */
public class CreeperGhast extends Ghast {
    public CreeperGhast(EntityType<? extends Ghast> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Ghast.createAttributes();
    }

    public static boolean checkSpawnRules(EntityType<CreeperGhast> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled() || !NightmareState.eclipse()) {
            return false;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL && random.nextInt(20) == 0 && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }
}
