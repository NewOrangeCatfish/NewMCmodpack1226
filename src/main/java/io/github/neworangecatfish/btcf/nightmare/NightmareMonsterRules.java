package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.tags.BiomeTags;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Small general rules of Nightmare Mode 1.1.6 (elmi2305, MIT; new code): monsters do not turn on witches or Withers, nor skeletons
 * on spiders; magic, wither and falling blocks cannot hurt witches, spiders and silverfish; on a Blood Moon villagers heal and no
 * slimes rise in swamps.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareMonsterRules {
    private NightmareMonsterRules() {}

    public static boolean spares(LivingEntity mob, LivingEntity target) {
        return mob instanceof Monster && (target instanceof Witch || target instanceof WitherBoss
                || mob instanceof AbstractSkeleton && target instanceof Spider);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && !e.getEntity().level().isClientSide && NightmareState.enabled()
                && spares(e.getEntity(), e.getNewTarget())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || !NightmareState.enabled()
                || !(victim instanceof Witch || victim instanceof Spider || victim instanceof Silverfish)) {
            return;
        }
        var source = e.getSource();
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.FALLING_BLOCK)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onVillagerTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Villager v && !v.level().isClientSide && v.tickCount % 20 == 0 && NightmareState.enabled()
                && NightmareState.bloodMoon() && v.isAlive()) {
            v.heal(20.0F);
        }
    }

    @SubscribeEvent
    public static void onSlimePlacement(MobSpawnEvent.SpawnPlacementCheck e) {
        // the height band and biomes of the swamp rule; slime chunks deeper down are left alone
        if (e.getEntityType() == EntityType.SLIME && e.getSpawnType() == MobSpawnType.NATURAL && NightmareState.enabled()
                && NightmareState.bloodMoon() && e.getPos().getY() > 50 && e.getPos().getY() < 70
                && e.getLevel().getBiome(e.getPos()).is(BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS)) {
            e.setResult(Event.Result.DENY);
        }
    }
}
