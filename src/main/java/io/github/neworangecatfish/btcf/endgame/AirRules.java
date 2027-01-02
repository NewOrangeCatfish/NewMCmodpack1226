package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's breathing rules (CE, the player's getNextAirUnderwater and recoverAirSupply).
 * <ul>
 * <li>Respiration works far better in a soulforged steel helm: one bit of air goes only 1 time in level squared plus one
 * (vanilla: 1 in level plus one).</li>
 * <li>After diving, a player's air starts to come back only after a second, then 11 a tick.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class AirRules {
    private AirRules() {}

    public static final int REFILL_DELAY = 20;
    public static final int REFILL_PER_TICK = 11;
    private static final String DELAY_KEY = "btcfAirDelay";

    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!e.canBreathe()) {
            p.getPersistentData().putInt(DELAY_KEY, REFILL_DELAY);
            int level = EnchantmentHelper.getRespiration(p);
            if (level > 0 && SoulforgedArmor.wearingHelm(p)) {
                e.setConsumeAirAmount(p.getRandom().nextInt(level * level + 1) > 0 ? 0 : 1);
            }
        } else if (e.canRefillAir()) {
            int delay = p.getPersistentData().getInt(DELAY_KEY);
            if (delay > 0) {
                p.getPersistentData().putInt(DELAY_KEY, delay - 1);
                e.setCanRefillAir(false);
            } else {
                e.setRefillAirAmount(REFILL_PER_TICK);
            }
        }
    }
}
