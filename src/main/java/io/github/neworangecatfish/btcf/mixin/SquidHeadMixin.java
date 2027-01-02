package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** A squid on a head: where it sits (BTW's height for each carrier), and that the player wearing it can hit it. */
@Mixin(Squid.class)
public abstract class SquidHeadMixin extends WaterAnimal {
    private SquidHeadMixin(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public double getMyRidingOffset() {
        return getVehicle() instanceof LivingEntity carrier
                ? SquidEvents.headOffset(carrier) - carrier.getPassengersRidingOffset()
                : super.getMyRidingOffset();
    }

    /** Forge: without this the crosshair passes through anything riding the looker. */
    @Override
    public boolean canRiderInteract() {
        return getVehicle() instanceof Player;
    }
}
