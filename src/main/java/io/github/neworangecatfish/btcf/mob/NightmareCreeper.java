package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Base of the Nightmare Mode creeper variants (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * a creeper with its own fuse length and blast size. The vanilla blast is replaced through {@code CreeperMixin}.
 */
public abstract class NightmareCreeper extends Creeper {
    protected NightmareCreeper(EntityType<? extends Creeper> type, Level level, int fuse) {
        super(type, level);
        ((CreeperAccessor) this).btcf$setMaxSwell(fuse);
    }

    /** Blast radius as a multiple of the stage radius (0 means no blast). */
    protected float blastMultiplier() {
        return 1.0F;
    }

    protected boolean blastSetsFire() {
        return false;
    }

    /** 0 = random as for any creeper, 1 = always charged, -1 = never charged. */
    public int chargeMode() {
        return 0;
    }

    /** True if Nightmare scaling may multiply the base speed (variants with their own speed say no). */
    public boolean scalesSpeed() {
        return false;
    }

    /** Extra stats on top of the generic creeper scaling. */
    public void applyNightmareStats(int p, boolean bloodMoon) {
    }

    /** Called from {@code CreeperMixin} in place of the vanilla blast. */
    public void variantExplode() {
        if (level().isClientSide) {
            return;
        }
        float base = NightmareState.enabled() ? NightmareMobs.blastRadius(this) : 3.0F * (isPowered() ? 2.0F : 1.0F);
        float radius = base * blastMultiplier();
        if (radius > 0.0F) {
            level().explode(this, getX(), getY(), getZ(), radius, blastSetsFire(), Level.ExplosionInteraction.MOB);
        }
        onBlast();
        discard();
    }

    /** Hook after the blast, before the creeper is removed. */
    protected void onBlast() {
    }

    /** Spawn rule shared by the variants: only while Nightmare Mode is on, then the usual monster rules. */
    public static boolean nightmareSpawn(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.enabled() && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    public static final int NITRO_FUSE = 15;
    public static final int OBSIDIAN_FUSE = 50;
    public static int lightningFuse(int p) {
        return NightmareRules.lightningCreeperFuse(p);
    }
}
