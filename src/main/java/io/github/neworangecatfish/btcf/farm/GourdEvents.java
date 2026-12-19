package io.github.neworangecatfish.btcf.farm;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** A fast arrow bursts a gourd (BTW onArrowImpact). */
public final class GourdEvents {
    @SubscribeEvent
    public void onArrow(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        HitResult r = event.getRayTraceResult();
        if (r.getType() != HitResult.Type.BLOCK) return;
        var level = arrow.level();
        if (level.isClientSide) return;
        var pos = ((BlockHitResult) r).getBlockPos();
        if (level.getBlockState(pos).getBlock() instanceof GourdBlock g) {
            Vec3 v = arrow.getDeltaMovement();
            if (v.lengthSqr() >= GourdBlock.ARROW_SPEED_SQUARED_TO_EXPLODE) {
                g.burst(level, pos);
                event.setCanceled(true);
                arrow.discard();
            }
        }
    }
}
