package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.core.nightmare.WitherRules;
import io.github.neworangecatfish.btcf.mixin.MobXpAccessor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.WitherMinion;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode Wither (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code, see {@link WitherRules}). Not ported:
 * the random teleport with a blast, the faster block breaking and the March (blood) Wither.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class WitherEvents {
    public static final String TIMER = "btcf_nm_w_timer";
    public static final String SUMMON = "btcf_nm_w_summon";
    public static final String REVIVED = "btcf_nm_w_revived";

    private WitherEvents() {}

    public static boolean revived(WitherBoss w) {
        return w.getPersistentData().getBoolean(REVIVED);
    }

    public static int timer(WitherBoss w) {
        return w.getPersistentData().getInt(TIMER);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getEntity() instanceof WitherBoss w) || e.getLevel().isClientSide || !NightmareState.enabled() || own(w)) {
            return;
        }
        if (!w.getPersistentData().contains(TIMER)) {
            w.getPersistentData().putInt(TIMER, WitherRules.START_TIMER);
            if (NightmareState.stage().progress() < NightmareStage.POST_WITHER.progress()) {
                ((MobXpAccessor) w).btcf$setXpReward(WitherRules.XP_BEFORE_WITHER_KILLED);
            }
            var armor = w.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                armor.setBaseValue(WitherRules.ARMOR);
            }
        }
    }

    /** The Wither shrugs off explosions, fire and magic. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof WitherBoss w && !w.level().isClientSide && NightmareState.enabled() && !(own(w))) {
            var src = e.getSource();
            if (src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) || src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)
                    || src.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || src.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof WitherBoss w) || w.level().isClientSide || !NightmareState.enabled() || own(w)) {
            return;
        }
        ServerLevel level = (ServerLevel) w.level();
        boolean end = WorldProgressData.get(level.getServer()).endReached;
        float damage = WitherRules.capDamage(e.getAmount(), end);
        e.setAmount(damage);
        var data = w.getPersistentData();
        data.putInt(TIMER, WitherRules.hurt(data.getInt(TIMER), damage));
        if (!NightmareToggles.cancer() && WitherRules.shouldRevive(damage, w.getHealth(), revived(w))) {
            w.setHealth(WitherRules.REVIVE_HEALTH);
            data.putBoolean(REVIVED, true);
            Player p = level.getNearestPlayer(w, 20.0D);
            if (p != null) {
                p.sendSystemMessage(Component.translatable("bosses.btcf.wither_revive_message"));
            }
            e.setCanceled(true);
        }
    }

    /** An iron golem that is after a player, within 6 blocks of the Wither, dies in a small blast and the Wither heals 1. */
    public static void killGolems(WitherBoss w) {
        for (IronGolem golem : w.level().getEntitiesOfClass(IronGolem.class, w.getBoundingBox().inflate(6.0D),
                g -> !(g instanceof WitherMinion) && g.getTarget() instanceof Player)) {
            golem.hurt(w.damageSources().magic(), 100.0F);
            w.level().explode(w, golem.getX(), golem.getY(), golem.getZ(), 2.0F, Level.ExplosionInteraction.NONE);
            w.heal(1.0F);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof WitherBoss w) || w.level().isClientSide || !NightmareState.enabled() || own(w)) {
            return;
        }
        ServerLevel level = (ServerLevel) w.level();
        if (w.tickCount % 40 == 0) {
            killGolems(w);
        }
        var data = w.getPersistentData();
        if (!data.contains(TIMER)) {
            data.putInt(TIMER, WitherRules.START_TIMER);
        }
        boolean revived = revived(w);
        int timer = WitherRules.tick(data.getInt(TIMER), w.getRandom().nextInt(5) + 1, revived);
        data.putInt(TIMER, timer);
        LivingEntity target = w.getTarget();
        if (w.tickCount % 10 == 0 && target instanceof ServerPlayer hunted) {
            io.github.neworangecatfish.btcf.net.BtcfNetwork.sendCue(hunted, io.github.neworangecatfish.btcf.net.BtcfNetwork.ClientCue.FEAR_FLOOR,
                    revived ? io.github.neworangecatfish.btcf.core.nightmare.FearRules.WITHER
                            : io.github.neworangecatfish.btcf.core.nightmare.FearRules.WITHER_PLAIN, 0);
        }
        if (target instanceof Player player && revived) {
            if (WitherRules.teleportsPlayer(timer) && timer < WitherRules.MINION_INTERVAL) {
                int x = w.getBlockX() + w.getRandom().nextInt(-5, 5);
                int z = w.getBlockZ() + w.getRandom().nextInt(-5, 5);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                player.teleportTo(x + 0.5, y, z + 0.5);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 1.0F);
            }
            if (WitherRules.burnsPlayer(timer) && timer < WitherRules.MINION_INTERVAL) {
                player.setSecondsOnFire(4);
            }
        }
        if (timer >= WitherRules.MINION_INTERVAL) {
            int summon = data.getInt(SUMMON);
            if (summon == 0) {
                level.playSound(null, w.blockPosition(), SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 0.6F, 1.0F);
            }
            data.putInt(SUMMON, ++summon);
            if (summon < WitherRules.SUMMON_TICKS) {
                w.setDeltaMovement(0.0, w.getDeltaMovement().y, 0.0);
            }
            if (summon >= WitherRules.SUMMON_TICKS) {
                spawnMinions(level, w, revived);
                data.putInt(SUMMON, 0);
                data.putInt(TIMER, 0);
            }
        }
    }

    public static void spawnMinions(ServerLevel level, WitherBoss w, boolean revived) {
        for (int i = 0; i < 3; i++) {
            int x = w.getBlockX() + w.getRandom().nextInt(-7, 8);
            int z = w.getBlockZ() + w.getRandom().nextInt(-7, 8);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (w.getY() + 5 < y) {
                x = w.getBlockX();
                z = w.getBlockZ();
                y = (int) (w.getY() + 2);
            }
            var kind = WitherRules.minion(revived, w.getRandom().nextFloat(), w.getHealth(), w.getRandom().nextBoolean());
            EntityType<?> type = switch (kind) {
                case WITHER_SKELETON -> EntityType.WITHER_SKELETON;
                case FIRE_CREEPER -> BtcfMobs.FIRE_CREEPER.get();
                case BLAZE -> EntityType.BLAZE;
                case DIRE_WOLF -> BtcfMobs.DIRE_WOLF.get();
            };
            var minion = type.create(level);
            if (minion == null) {
                continue;
            }
            minion.moveTo(x + 0.5, kind == WitherRules.Minion.BLAZE ? y + w.getRandom().nextInt(5) : y, z + 0.5, w.getYRot(), w.getXRot());
            if (minion instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.EVENT, null, null);
                if (kind == WitherRules.Minion.WITHER_SKELETON && w.getRandom().nextFloat() < 0.3F) {
                    mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                }
                if (w.getTarget() != null) {
                    mob.setTarget(w.getTarget());
                }
            }
            level.addFreshEntity(minion);
        }
    }

    /** The bosses that are Withers only in shape run their own fight. */
    private static boolean own(WitherBoss w) {
        return w instanceof io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither
                || w instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither;
    }
}
