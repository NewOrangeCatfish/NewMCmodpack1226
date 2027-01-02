package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: more zombies carry an iron sword or shovel as the world goes on (1.1.6, elmi2305, MIT; new code). */
@Mixin(Zombie.class)
public abstract class ZombieIronToolMixin {
    @ModifyConstant(method = "populateDefaultEquipmentSlots", constant = @Constant(floatValue = 0.05F))
    private float btcf$ironToolHard(float chance) {
        return NightmareState.enabled() ? MobScaling.zombieIronToolChance(NightmareState.stage().progress(), NightmareState.bloodMoon()) : chance;
    }

    @ModifyConstant(method = "populateDefaultEquipmentSlots", constant = @Constant(floatValue = 0.01F))
    private float btcf$ironTool(float chance) {
        return NightmareState.enabled() ? MobScaling.zombieIronToolChance(NightmareState.stage().progress(), NightmareState.bloodMoon()) : chance;
    }
}
