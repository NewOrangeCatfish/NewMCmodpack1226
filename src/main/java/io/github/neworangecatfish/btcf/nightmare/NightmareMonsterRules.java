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

    private static final String DEFLECTED_AT = "btcf_nm_deflected";
    private static final int DEFLECT_COOLDOWN = 40;

    /**
     * A monster with a weapon in hand knocks arrows back: one in 8 before the Nether, one in 2 after the dragon, then not again
     * for 2 seconds. Endermen are immune to lightning.
     */
    @SubscribeEvent
    public static void onArrowOrLightning(LivingAttackEvent e) {
        if (e.getEntity().level().isClientSide() || !NightmareState.enabled()) {
            return;
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.monster.EnderMan && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT)) {
            e.setCanceled(true);
            return;
        }
        // a rotten arrow breaks on a monster without hurting it
        if (e.getEntity() instanceof Monster && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Arrow rotten
                && rotten.getTags().contains(io.github.neworangecatfish.btcf.item.ArrowItems.ROTTEN_TAG)) {
            rotten.playSound(net.minecraft.sounds.SoundEvents.ITEM_BREAK, 1.0F, 1.2F);
            rotten.discard();
            e.setCanceled(true);
            return;
        }
        if (e.getEntity() instanceof Monster monster && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Arrow arrow
                && tryDeflect(monster, arrow, monster.getRandom().nextInt(deflectBound(NightmareState.stage().progress())))) {
            e.setCanceled(true);
        }
    }

    public static int deflectBound(int progress) {
        return Math.max(1, 8 - progress * 2);
    }

    /** Sends a new arrow back the way this one came, at two thirds of its speed, when the roll is 0. */
    public static boolean tryDeflect(Monster monster, net.minecraft.world.entity.projectile.AbstractArrow arrow, int roll) {
        long now = monster.level().getGameTime();
        var data = monster.getPersistentData();
        if (roll != 0 || arrow.isRemoved() || !HeldWeapons.isFast(monster.getMainHandItem())
                || data.contains(DEFLECTED_AT) && now - data.getLong(DEFLECTED_AT) < DEFLECT_COOLDOWN) {
            return false;
        }
        var back = EntityType.ARROW.create(monster.level());
        if (back == null) {
            return false;
        }
        var v = arrow.getDeltaMovement();
        back.moveTo(arrow.getX(), arrow.getY(), arrow.getZ(), arrow.getYRot() + 180.0F, -arrow.getXRot());
        back.setDeltaMovement(-v.x / 1.5, -v.y, -v.z / 1.5);
        arrow.discard();
        monster.level().addFreshEntity(back);
        monster.playSound(net.minecraft.sounds.SoundEvents.ITEM_BREAK, 1.0F, 2.0F);
        monster.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        data.putLong(DEFLECTED_AT, now);
        return true;
    }
}
