package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.BlackHoleRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Void Creeper (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): fuse 50, no blast of its own; when it
 * goes off it leaves a {@link BlackHole} whose radius grows with the world stage. Needs the challenge config More Variants.
 */
public class VoidCreeper extends NightmareCreeper {
    public VoidCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, 50);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    @Override
    protected float blastMultiplier() {
        return 0.0F;
    }

    @Override
    protected void onBlast() {
        int stage = NightmareState.enabled() ? NightmareState.stage().progress() : 0;
        level().addFreshEntity(BlackHole.create(level(), getX(), getY(), getZ(), BlackHoleRules.radius(stage)));
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && nightmareSpawn(type, level, reason, pos, random);
    }
}
