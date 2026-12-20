package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NiteRules;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode challenge NITE (Nightmare Is Too Easy; idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * a player holds 3 hearts and 3 shanks and gains one of each for every 3 experience levels, raw food is safe, the hunger and health
 * status penalties are off, exhaustion is paid in proportion to the food pool, and mobs grow with world time. Switched by the
 * server config {@code nightmare.nite}; the numbers are in {@link NiteRules}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NiteMode {
    /** Persistent flag on a player whose max health NITE changed, so it can be given back when the config is switched off. */
    public static final String APPLIED = "btcf_nite_applied";

    private NiteMode() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide || e.player.tickCount % 10 != 0) {
            return;
        }
        applyTo(e.player);
    }

    /** Sets the food cap and the max health of a player from the experience level (or gives the normal values back). Returns true if NITE is on. */
    public static boolean applyTo(Player p) {
        BtcfPlayerData d = BtcfPlayerData.get(p);
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (!NightmareToggles.nite()) {
            if (d != null && d.hunger.cap() != NiteRules.MAX_FOOD) {
                d.hunger.setCap(NiteRules.MAX_FOOD);
            }
            if (p.getPersistentData().getBoolean(APPLIED)) {
                p.getPersistentData().remove(APPLIED);
                if (health != null) {
                    health.setBaseValue(NiteRules.MAX_HEALTH);
                }
            }
            return false;
        }
        if (d != null) {
            d.hunger.setCap(NiteRules.foodCap(p.experienceLevel));
        }
        if (health != null && !NightmareState.noHit()) {
            double want = NiteRules.maxHealth(p.experienceLevel);
            if (health.getBaseValue() != want) {
                health.setBaseValue(want);
            }
            p.getPersistentData().putBoolean(APPLIED, true);
            if (p.getHealth() > p.getMaxHealth()) {
                p.setHealth(p.getMaxHealth());
            }
        }
        return true;
    }

    /** Raw food is safe: the Hunger and Poison effects a food just gave are taken off again. */
    @SubscribeEvent
    public static void onFoodEaten(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity().level().isClientSide || !(e.getEntity() instanceof Player p) || !NightmareToggles.nite()) {
            return;
        }
        ItemStack stack = e.getItem();
        var food = stack.getFoodProperties(p);
        if (food == null) {
            return;
        }
        for (var pair : food.getEffects()) {
            MobEffect type = pair.getFirst().getEffect();
            var key = BuiltInRegistries.MOB_EFFECT.getKey(type);
            if (key != null && NiteRules.isFoodPoison(key.toString())) {
                p.removeEffect(type);
            }
        }
    }

    /** Factor mob health and damage are multiplied by right now (1 when NITE is off). */
    public static double mobMultiplier(LivingEntity mob) {
        if (!NightmareToggles.nite()) {
            return 1.0;
        }
        return NiteRules.mobMultiplier(mob.level().getDayTime(), NightmareState.stage().progress());
    }
}
