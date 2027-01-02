package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.mite.MiteMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Mobs Enhancement Addon slimes (M.E.A. 0.3.1 by Pot_Tx, MIT; new code): core slimes call ordinary slimes and merge them into a larger one. */
public final class MeaSlimes {
    private MeaSlimes() {}

    public static final String CORE = "btcf_mea_core";
    static final String COOLDOWN = "btcf_mea_merge_cd";

    public static boolean isCore(Slime s) {
        return s.getPersistentData().getBoolean(CORE);
    }

    /** Set while a slime is splitting: its children are not rolled for a core one by one. */
    private static boolean splitting;
    private static boolean splitOwesCore;

    /** A freshly spawned slime smaller than size 4 is a core 1 time in 4. */
    public static void join(Slime s) {
        if (s instanceof MiteMob) {
            return;
        }
        boolean core;
        if (splitting) {
            core = splitOwesCore;
            splitOwesCore = false;
        } else {
            core = MeaRules.slimeMayBeCore(s.getSize()) && s.getRandom().nextInt(MeaRules.SLIME_CORE_ODDS) == 0;
        }
        if (core) {
            makeCore(s);
        }
    }

    private static void makeCore(Slime s) {
        s.getPersistentData().putBoolean(CORE, true);
        s.getPersistentData().putInt(COOLDOWN, MeaRules.SLIME_MERGE_COOLDOWN);
    }

    public static void splitStarts(Slime parent) {
        if (parent.level().isClientSide || parent instanceof MagmaCube || parent instanceof MiteMob || !MeaState.enabled()
                || parent.getSize() <= 1 || !parent.isDeadOrDying()) {
            return;
        }
        splitting = true;
        splitOwesCore = MeaRules.splitMakesCore(parent.getSize(), isCore(parent));
    }

    public static void splitEnds() {
        splitting = false;
        splitOwesCore = false;
    }

    /** Health is (size, plus one once the Nether is reached) squared; only the smallest slimes give experience. */
    public static void sized(Slime s, boolean fullHealth) {
        if (s.level() == null || s.level().isClientSide || s instanceof MiteMob || !MeaState.enabled()) {
            return;
        }
        boolean magma = s instanceof MagmaCube;
        var health = s.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(magma ? MeaRules.magmaCubeHealth(s.getSize(), MeaState.level()) : MeaRules.slimeHealth(s.getSize(), MeaState.level()));
            if (fullHealth) {
                s.setHealth(s.getMaxHealth());
            }
        }
        if (!magma) {
            ((io.github.neworangecatfish.btcf.mixin.MobXpAccessor) s).btcf$setXpReward(MeaRules.slimeXp(s.getSize()));
        }
    }

    public static List<Slime> callable(Slime core) {
        var box = core.getBoundingBox().inflate(MeaRules.SLIME_CALL_RANGE, MeaRules.SLIME_CALL_HEIGHT, MeaRules.SLIME_CALL_RANGE);
        return core.level().getEntitiesOfClass(Slime.class, box, o -> o != core && !(o instanceof MagmaCube) && o.isAlive()
                && !(o instanceof io.github.neworangecatfish.btcf.mite.MiteMob)
                && !isCore(o) && o.getSize() == core.getSize());
    }

    /** Called every 10 ticks for each slime. */
    static void tick(Slime s) {
        if (!isCore(s) || !s.isAlive()) {
            return;
        }
        var data = s.getPersistentData();
        int cd = data.getInt(COOLDOWN) - 10;
        if (cd > 0) {
            data.putInt(COOLDOWN, cd);
            return;
        }
        List<Slime> others = callable(s);
        if (others.size() < 2) {
            data.putInt(COOLDOWN, 0);
            return;
        }
        double near = MeaRules.slimeMergeRange(s.getSize());
        List<Slime> touching = others.stream().filter(o -> s.getBoundingBox().inflate(near).intersects(o.getBoundingBox())).toList();
        if (touching.size() >= 2) {
            merge(s, touching.get(0), touching.get(1));
            return;
        }
        for (Slime o : others) {
            if (o.onGround()) { // a hop toward the core
                Vec3 to = new Vec3(s.getX() - o.getX(), 0.0, s.getZ() - o.getZ());
                if (to.lengthSqr() > 1.0E-4) {
                    Vec3 dir = to.normalize().scale(0.25);
                    o.setDeltaMovement(dir.x, 0.35, dir.z);
                    o.setYRot((float) (Math.toDegrees(Math.atan2(-dir.x, dir.z))));
                }
            }
        }
    }

    static void merge(Slime core, Slime a, Slime b) {
        int doubled = core.getSize() * 2;
        a.discard();
        b.discard();
        core.setSize(doubled, true);
        if (!MeaRules.slimeMayBeCore(doubled)) {
            core.getPersistentData().remove(CORE);
        }
        core.getPersistentData().putInt(COOLDOWN, MeaRules.SLIME_MERGE_COOLDOWN);
    }
}
