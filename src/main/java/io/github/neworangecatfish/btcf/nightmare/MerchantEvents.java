package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode Merchant (Nightmare Mode 1.1.6, MIT; new code): during an eclipse a librarian turns into a Nightmare
 * Merchant after 600 ticks. The Merchant has 800 health, walks at 0.27, hits back for 6 against whoever hurts it and
 * heals three times the damage it takes.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MerchantEvents {
    private MerchantEvents() {}

    public static final String COUNTDOWN = "btcf_nm_merchant_cd";
    public static final int CONVERSION_TICKS = 600;
    public static final double MERCHANT_HEALTH = 800.0;
    public static final double MERCHANT_SPEED = 0.27;
    public static final float RETALIATION = 6.0F;
    public static final float HEAL_FACTOR = 3.0F;

    public static boolean isMerchant(LivingEntity e) {
        return e instanceof BtcfVillager v && BtcfVillagers.MERCHANT.equals(v.btcfProfessionName());
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof BtcfVillager v) || v.level().isClientSide || !"librarian".equals(v.btcfProfessionName())) {
            return;
        }
        if (!NightmareState.enabled() || !NightmareState.eclipse()) {
            return;
        }
        int left = v.getPersistentData().contains(COUNTDOWN) ? v.getPersistentData().getInt(COUNTDOWN) : CONVERSION_TICKS;
        if (--left > 0) {
            v.getPersistentData().putInt(COUNTDOWN, left);
            return;
        }
        convert(v);
    }

    /** Turns a villager into a Merchant in place: profession, health, speed, a fresh trade list. */
    public static void convert(BtcfVillager v) {
        VillagerData data = v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get(BtcfVillagers.MERCHANT).get()).setLevel(1);
        v.setVillagerData(data);
        v.setVillagerXp(0);
        v.getPersistentData().remove(COUNTDOWN);
        v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(MERCHANT_HEALTH);
        v.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(MERCHANT_SPEED);
        v.setHealth((float) MERCHANT_HEALTH);
        v.setPersistenceRequired();
        v.resetTrades();
        if (v.level() instanceof net.minecraft.server.level.ServerLevel level) {
            io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fireNear(level, v.blockPosition(), 16.0, "nm_nightmare_merchant",
                    io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts());
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!isMerchant(e.getEntity()) || e.getEntity().level().isClientSide) {
            return;
        }
        DamageSource src = e.getSource();
        if (src.getEntity() instanceof LivingEntity attacker && attacker != e.getEntity()) {
            attacker.hurt(attacker.damageSources().generic(), RETALIATION);
            if (attacker instanceof net.minecraft.world.entity.Mob mob) {
                mob.setTarget(null);
            }
        }
        e.getEntity().heal(e.getAmount() * HEAL_FACTOR);
        e.getEntity().playSound(net.minecraft.sounds.SoundEvents.WITCH_AMBIENT, 2.0F, 0.1F);
    }
}
