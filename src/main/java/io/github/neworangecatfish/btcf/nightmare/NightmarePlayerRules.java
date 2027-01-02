package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.PlayerNightmareRules;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode's rules for the player (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): golden apples, water
 * bottles, blocked beds, drowning in Bloodmare, and the NoHit and Unkillable Mobs challenges.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmarePlayerRules {
    public static final String APPLE_READY = "btcf_nm_apple_ready";
    private static final String WATER_TICKS = "btcf_nm_sea_ticks";
    private static final String NO_HIT_APPLIED = "btcf_nm_nohit";

    private NightmarePlayerRules() {}

    private static boolean golden(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    /** True while a golden apple cannot be eaten: the player is hungry from a sickness, or ate one a short time ago. */
    public static boolean appleBlocked(Player p) {
        return p.hasEffect(MobEffects.HUNGER) || p.getPersistentData().getLong(APPLE_READY) > p.level().getGameTime();
    }

    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start e) {
        if (NightmareState.enabled() && e.getEntity() instanceof Player p && golden(e.getItem()) && appleBlocked(p)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity().level().isClientSide || !NightmareState.enabled() || !(e.getEntity() instanceof Player p)) {
            return;
        }
        ItemStack used = e.getItem();
        if (used.is(Items.GOLDEN_APPLE)) {
            goldenApple(p, false);
        } else if (used.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            goldenApple(p, true);
        } else if (used.is(Items.POTION) && PotionUtils.getPotion(used) == Potions.WATER) {
            drinkWater(p);
        }
    }

    /** What a golden apple gives on top of the game's own effects, and the wait before the next one. */
    public static void goldenApple(Player p, boolean enchanted) {
        int wait = PlayerNightmareRules.appleWait(enchanted);
        p.getPersistentData().putLong(APPLE_READY, p.level().getGameTime() + wait);
        p.getCooldowns().addCooldown(Items.GOLDEN_APPLE, wait);
        p.getCooldowns().addCooldown(Items.ENCHANTED_GOLDEN_APPLE, wait);
        boolean noHit = NightmareState.noHit();
        if (noHit) {
            p.removeEffect(MobEffects.ABSORPTION);
        }
        if (!enchanted) {
            if (!noHit) {
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, PlayerNightmareRules.APPLE_ABSORPTION_TICKS, 4));
            }
            return;
        }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 3));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 0));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0));
        if (!p.hasEffect(MobEffects.DAMAGE_BOOST)) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        }
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 600, 1));
    }

    /** A bottle of water puts a fire out and clears nausea, blindness, weakness and slowness. */
    public static void drinkWater(Player p) {
        p.clearFire();
        p.removeEffect(MobEffects.CONFUSION);
        p.removeEffect(MobEffects.BLINDNESS);
        p.removeEffect(MobEffects.WEAKNESS);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    /** No sleeping in a bed with a block on top of it. */
    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent e) {
        if (!NightmareState.enabled() || e.getPos() == null) {
            return;
        }
        var level = e.getEntity().level();
        var state = level.getBlockState(e.getPos());
        var head = e.getPos();
        if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.FOOT) {
            Direction facing = state.getValue(BedBlock.FACING);
            head = head.relative(facing);
        }
        if (!level.getBlockState(head.above()).isAir()) {
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) {
            return;
        }
        if (p.tickCount % 10 == 0) {
            keepNoHit(p);
        }
        if (NightmareState.enabled() && io.github.neworangecatfish.btcf.config.BtcfConfig.nightmareBloodmare()) {
            seaOfDeath(p);
        }
    }

    /** NoHit holds the maximum health at half a heart; turning it off gives the hearts back. */
    public static void keepNoHit(Player p) {
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        var data = p.getPersistentData();
        if (NightmareState.enabled() && NightmareState.noHit()) {
            data.putBoolean(NO_HIT_APPLIED, true);
            if (health.getBaseValue() != NightmareRules.NO_HIT_MAX_HEALTH) {
                health.setBaseValue(NightmareRules.NO_HIT_MAX_HEALTH);
            }
            if (p.getHealth() > p.getMaxHealth()) {
                p.setHealth(p.getMaxHealth());
            }
        } else if (data.getBoolean(NO_HIT_APPLIED)) {
            data.remove(NO_HIT_APPLIED);
            health.setBaseValue(20.0);
        }
    }

    /** Bloodmare: the water burns. Thirty ticks in it, adding up, cost half a heart. */
    public static void seaOfDeath(Player p) {
        var data = p.getPersistentData();
        int t = data.getInt(WATER_TICKS);
        if (p.isInWater()) {
            if (++t >= PlayerNightmareRules.SEA_TICKS) {
                p.hurt(p.damageSources().drown(), 1.0F);
                t = 0;
            }
        } else {
            t = Math.max(t - 1, 0);
        }
        data.putInt(WATER_TICKS, t);
    }

    /** NoHit: an ender pearl does not hurt. */
    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl e) {
        if (NightmareState.enabled() && NightmareState.noHit()) {
            e.setAttackDamage(0.0F);
        }
    }

    /** Unkillable Mobs: a blow from a player's own hand does no damage to anything alive (it still knocks back). */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (!victim.level().isClientSide && NightmareState.enabled() && NightmareState.unkillableMobs()
                && !(victim instanceof Player) && e.getSource().getDirectEntity() instanceof Player) {
            e.setAmount(0.0F);
        }
    }
}
