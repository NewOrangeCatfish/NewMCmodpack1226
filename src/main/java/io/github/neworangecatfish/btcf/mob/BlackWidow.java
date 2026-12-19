package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Nightmare Mode Black Widow Spider (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): slow (0.45 of the
 * old 0.8 spider speed, here 0.169), its bite poisons (II) for 70 ticks plus 30 per stage, and whoever hurts it gets Mining
 * Fatigue II for 5 seconds. Drops string, fermented spider eyes and, after hardmode, spider fangs. Needs More Variants.
 */
public class BlackWidow extends Spider {
    public static final double SPEED = 0.16875D;

    public BlackWidow(EntityType<? extends Spider> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MOVEMENT_SPEED, SPEED);
    }

    public static int poisonTicks(int stage) {
        return 70 + stage * 30;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, poisonTicks(NightmareState.stage().progress()), 1));
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            attacker.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1));
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!recentlyHit) {
            return;
        }
        int count = random.nextInt(2 + looting);
        for (int i = 0; i < count; i++) {
            if (random.nextInt(16) == 0 && NightmareState.stage().progress() > 0) {
                var fangs = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "nm_spider_fangs"));
                if (fangs != null) {
                    spawnAtLocation(new ItemStack(fangs));
                }
            }
            if (random.nextInt(4) == 0) {
                spawnAtLocation(new ItemStack(Items.STRING));
            }
            if (random.nextInt(4) == 0) {
                spawnAtLocation(new ItemStack(Items.FERMENTED_SPIDER_EYE));
            }
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && NightmareCreeper.nightmareSpawn(type, level, reason, pos, random);
    }
}
