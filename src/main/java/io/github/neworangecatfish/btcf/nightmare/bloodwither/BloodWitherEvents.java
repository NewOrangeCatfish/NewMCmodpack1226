package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.core.nightmare.bloodwither.BloodWitherRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/** Rules around the Bloodwither fight that are not part of the entity itself. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BloodWitherEvents {
    private BloodWitherEvents() {}

    public static boolean isSummonedDragon(net.minecraft.world.entity.Entity e) {
        return e instanceof EnderDragon && e.getPersistentData().getBoolean(BloodWither.SUMMON_TAG);
    }

    /**
     * Skulls of the Bloodwither hit for 15, the laser ones for 50. The dragon it calls is not the real Ender Dragon: a hit that would
     * kill it removes it quietly, so no dragon-kill rule (stage, advancement, endermen) fires for it.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof WitherSkull skull && skull.getOwner() instanceof BloodWither) {
            e.setAmount(skull.getPersistentData().getBoolean(BloodWither.LASER_TAG) ? BloodWitherRules.LASER_SKULL_DAMAGE : BloodWitherRules.SKULL_DAMAGE);
        }
        if (isSummonedDragon(e.getEntity()) && e.getAmount() >= e.getEntity().getHealth() && !e.getEntity().level().isClientSide) {
            e.setCanceled(true);
            e.getEntity().discard();
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof BloodWither w && w.level() instanceof ServerLevel level) {
            BtcfAdvancementApi.fireNear(level, w.blockPosition(), 64.0, "nm_kill_bloodwither", Map.of());
        }
    }

    /** What a player drops during the fight burns: items that are not fire resistant are destroyed. */
    /** Out of the fight (gone to the sky) it does not use its heads: the source stops the Wither's own thinking then. */
    @SubscribeEvent
    public static void onSkull(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && !e.loadedFromDisk() && e.getEntity() instanceof WitherSkull skull
                && skull.getOwner() instanceof BloodWither w && !w.isActive() && w.getInvulnerableTicks() <= 0
                && !skull.getPersistentData().getBoolean(BloodWither.LASER_TAG)) {
            e.setCanceled(true);
        }
    }

    /** Nor does it take the Wither's 1 health a second while it is away. */
    @SubscribeEvent
    public static void onHeal(net.minecraftforge.event.entity.living.LivingHealEvent e) {
        if (e.getEntity() instanceof BloodWither w && !w.level().isClientSide && !w.isActive() && w.getInvulnerableTicks() <= 0
                && e.getAmount() == 1.0F) {
            e.setCanceled(true);
        }
    }

    /** No squid below the arena lives through the fight. */
    @SubscribeEvent
    public static void onSquid(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof net.minecraft.world.entity.animal.Squid squid && !squid.level().isClientSide
                && squid.tickCount % 10 == 0 && squid.getY() <= BloodRitual.HEIGHT
                && BloodWither.isBossAbove(squid.level(), squid.position(), 128.0)) {
            squid.discard();
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        // the same reach as the explosion rule below: the arena, not the whole server
        if (!e.getPlayer().level().isClientSide && BloodWither.isBossNear(e.getPlayer().level(), e.getPlayer().position(), 80.0)) {
            var item = e.getEntity();
            item.setSecondsOnFire(5);
            item.hurt(item.level().damageSources().inFire(), 3.0F);
        }
    }

    /** Blasts never break the arena floor: the obsidian and crying obsidian layer under a Bloodwither. */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        if (!BloodWither.isBossActive() || !(e.getLevel() instanceof ServerLevel level)) {
            return;
        }
        var floorY = level.getEntitiesOfClass(BloodWither.class, new net.minecraft.world.phys.AABB(e.getExplosion().getPosition(), e.getExplosion().getPosition()).inflate(80.0));
        if (floorY.isEmpty()) {
            return;
        }
        e.getAffectedBlocks().removeIf(pos -> {
            var state = level.getBlockState(pos);
            if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.CRYING_OBSIDIAN)) {
                return false;
            }
            for (BloodWither w : floorY) {
                int[] o = w.origin();
                if (o != null && pos.getY() == o[1] - 1 && Math.abs(pos.getX() - o[0]) <= 31 && Math.abs(pos.getZ() - o[2]) <= 31) {
                    return true;
                }
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void serverStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        BloodWither.clearActive();
    }
}
