package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Fire Spider (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a spider that sets what
 * it bites on fire for 2 to 4 seconds, is immune to fire, and drops a fire charge one time in four. Speed is 0.7 of the
 * old 0.8 spider speed, here 0.2625. Needs the challenge config More Variants.
 */
public class FireSpider extends Spider {
    public static final double SPEED = 0.2625D;

    public FireSpider(EntityType<? extends Spider> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MOVEMENT_SPEED, SPEED);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        target.setSecondsOnFire(2 + random.nextInt(3));
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (random.nextInt(4) == 0) {
            spawnAtLocation(new ItemStack(Items.FIRE_CHARGE, 1 + looting));
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && NightmareCreeper.nightmareSpawn(type, level, reason, pos, random);
    }
}
