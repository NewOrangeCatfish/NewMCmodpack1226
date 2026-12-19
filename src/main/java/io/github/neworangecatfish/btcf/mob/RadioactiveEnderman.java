package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Radioactive Enderman (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): an enderman whose
 * hit poisons for 4 seconds unless the victim already is poisoned; after hardmode it drops fermented spider eyes. Needs More Variants.
 */
public class RadioactiveEnderman extends EnderMan {
    public RadioactiveEnderman(EntityType<? extends EnderMan> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EnderMan.createAttributes();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living && !living.hasEffect(MobEffects.POISON)) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
        }
        return super.doHurtTarget(target);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit && NightmareState.stage().progress() > 0) {
            int count = random.nextInt(2 + looting) + 1;
            for (int i = 0; i < count; i++) {
                if (random.nextInt(4) == 0) {
                    spawnAtLocation(new ItemStack(Items.FERMENTED_SPIDER_EYE));
                }
            }
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && NightmareCreeper.nightmareSpawn(type, level, reason, pos, random);
    }
}
