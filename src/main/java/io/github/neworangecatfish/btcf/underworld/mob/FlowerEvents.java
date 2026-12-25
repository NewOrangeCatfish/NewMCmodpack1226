package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** Half of a flower creature's hit on a player goes past their armour, on top of what the armour lets through. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class FlowerEvents {
    private static final Map<LivingEntity, Float> RAW = new WeakHashMap<>();

    private FlowerEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Player player && e.getSource().getDirectEntity() instanceof FlowerMob) {
            RAW.put(player, e.getAmount());
        } else {
            RAW.remove(e.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        Float raw = RAW.remove(e.getEntity());
        if (raw != null) {
            e.setAmount(e.getAmount() + raw / 2.0F);
        }
    }
}
