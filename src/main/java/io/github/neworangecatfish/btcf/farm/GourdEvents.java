package io.github.neworangecatfish.btcf.farm;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** A fast arrow bursts a gourd, or a vanilla melon into 2 mashed melon (BTW onArrowImpact). */
public final class GourdEvents {
    @SubscribeEvent
    public void onArrow(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        HitResult r = event.getRayTraceResult();
        if (r.getType() != HitResult.Type.BLOCK) return;
        var level = arrow.level();
        if (level.isClientSide) return;
        var pos = ((BlockHitResult) r).getBlockPos();
        var block = level.getBlockState(pos).getBlock();
        boolean gourd = block instanceof GourdBlock;
        boolean melon = block == net.minecraft.world.level.block.Blocks.MELON;
        if (gourd || melon) {
            Vec3 v = arrow.getDeltaMovement();
            if (v.lengthSqr() >= GourdBlock.ARROW_SPEED_SQUARED_TO_EXPLODE) {
                if (gourd) ((GourdBlock) block).burst(level, pos);
                else GourdBlock.burst(level, pos, io.github.neworangecatfish.btcf.registry.BtcfItems.get("mashed_melon"), 2);
                event.setCanceled(true);
                arrow.discard();
            }
        }
    }
}
