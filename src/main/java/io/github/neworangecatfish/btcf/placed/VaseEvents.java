package io.github.neworangecatfish.btcf.placed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** An arrow breaks a vase (BTW VaseBlock.onArrowImpact, read). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class VaseEvents {
    private VaseEvents() {}

    /** An arrow breaks a vase (BTW VaseBlock.onArrowImpact). */
    @SubscribeEvent
    public static void onArrowImpact(net.minecraftforge.event.entity.ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof net.minecraft.world.entity.projectile.AbstractArrow) || e.getProjectile().level().isClientSide
                || !(e.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult hit)) {
            return;
        }
        Level level = e.getProjectile().level();
        if (level.getBlockState(hit.getBlockPos()).getBlock() instanceof VaseBlock vase) {
            vase.breakVase(level, hit.getBlockPos());
        }
    }
}
