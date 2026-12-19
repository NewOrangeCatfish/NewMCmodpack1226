package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Nightmare Mode Gel Creeper (numbers from Nightmare Mode, MIT): 4 health, never charged, and a player who hits it with
 * something in hand drops that item and gets 6 seconds of mining fatigue.
 */
public class GelCreeper extends NightmareCreeper {
    public GelCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, 30);
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    public static boolean checkSpawnRules(EntityType<? extends net.minecraft.world.entity.monster.Monster> type, net.minecraft.world.level.ServerLevelAccessor level,
                                          net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.moreVariants() && nightmareSpawn(type, level, reason, pos, random);
    }

    @Override
    public int chargeMode() {
        return -1;
    }

    @Override
    public void applyNightmareStats(int p, boolean bloodMoon) {
        NightmareMobs.setBase(this, Attributes.MAX_HEALTH, NightmareRules.GEL_CREEPER_HEALTH);
        setHealth(getMaxHealth());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player && !player.getMainHandItem().isEmpty()) {
            playSound(net.minecraft.sounds.SoundEvents.SLIME_ATTACK, 1.0F, 1.0F);
            player.drop(player.getMainHandItem().split(1), true);
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 0));
        }
        return super.hurt(source, amount);
    }
}
