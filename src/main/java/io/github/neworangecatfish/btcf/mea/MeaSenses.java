package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** M.E.A. senses: four sight points, see through glass and leaves, a view cone, and mobs that sense through walls. */
public final class MeaSenses {
    /** True when the player is within 8 blocks of an Ender Dragon, 4 of an Enderman, or looks straight at an Enderman in sight within 64 blocks. */
    public static boolean nearEnd(net.minecraft.world.entity.player.Player p) {
        var level = p.level();
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EnderDragon.class, p.getBoundingBox().inflate(MeaRules.GLOOM_DRAGON_RANGE)).isEmpty()
                || !level.getEntitiesOfClass(net.minecraft.world.entity.monster.EnderMan.class, p.getBoundingBox().inflate(MeaRules.GLOOM_ENDERMAN_RANGE)).isEmpty()) {
            return true;
        }
        net.minecraft.world.phys.Vec3 look = p.getViewVector(1.0F).normalize();
        for (var em : level.getEntitiesOfClass(net.minecraft.world.entity.monster.EnderMan.class, p.getBoundingBox().inflate(MeaRules.GLOOM_STARE_RANGE))) {
            net.minecraft.world.phys.Vec3 delta = new net.minecraft.world.phys.Vec3(em.getX() - p.getX(), em.getEyeY() - p.getEyeY(), em.getZ() - p.getZ());
            double dist = delta.length();
            if (MeaRules.staringAt(look.dot(delta.normalize()), dist) && p.hasLineOfSight(em)) {
                return true;
            }
        }
        return false;
    }

    public static final String XRAY = "btcf_mea_xray";

    private MeaSenses() {}

    public static boolean hasXray(Mob mob) {
        return mob.getPersistentData().getBoolean(XRAY);
    }

    public static boolean holdsTool(Mob mob) {
        ItemStack held = mob.getMainHandItem();
        return !held.isEmpty() && held.getItem() instanceof TieredItem;
    }

    /** Eye, top, middle and feet of the target; a clear line to any of them counts. */
    public static boolean anyPointVisible(Mob mob, LivingEntity target) {
        Vec3 eye = mob.getEyePosition();
        double h = target.getBbHeight();
        double[] heights = {target.getEyeHeight(), h, h / 2.0, 0.0};
        for (double dy : heights) {
            if (clearLine(mob.level(), eye, new Vec3(target.getX(), target.getY() + dy, target.getZ()), mob)) {
                return true;
            }
        }
        return false;
    }

    /** What a mob checks when it looks for a new target; a mob that already has one keeps it without the cone. */
    public static boolean canPickTarget(Mob mob, LivingEntity target) {
        if (hasXray(mob)) {
            return true;
        }
        if (mob.getTarget() == null && !inCone(mob, target)) {
            return false;
        }
        return anyPointVisible(mob, target);
    }

    public static boolean inCone(Mob mob, LivingEntity target) {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double toTarget = Math.atan2(-dx, dz) * (180.0 / Math.PI);
        double off = Mth.wrapDegrees(toTarget - mob.getYHeadRot());
        return MeaRules.inSightCone(off, mob.distanceToSqr(target), target.isShiftKeyDown());
    }

    /** A line is clear when every block it meets lets light through (glass, leaves, bars ...). */
    public static boolean clearLine(Level level, Vec3 from, Vec3 to, Mob mob) {
        Vec3 start = from;
        Vec3 dir = to.subtract(from);
        double len = dir.length();
        if (len < 1.0E-4) {
            return true;
        }
        Vec3 step = dir.scale(0.05 / len);
        for (int i = 0; i < 40; i++) {
            BlockHitResult hit = level.clip(new ClipContext(start, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
            if (level.getBlockState(hit.getBlockPos()).canOcclude()) {
                return false;
            }
            start = hit.getLocation().add(step);
            if (start.distanceToSqr(to) < 0.01) {
                return true;
            }
        }
        return false;
    }
}
