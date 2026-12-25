package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the Awakened Wither's skulls do to what they hit, and the hold it has on its target's hands. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class AwakenedEvents {
    private AwakenedEvents() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof WitherSkull skull) || !(skull.getOwner() instanceof AwakenedWither)) {
            return;
        }
        LivingEntity hit = e.getEntity();
        e.setAmount(skull.getPersistentData().getBoolean(AwakenedWither.RAIN_TAG) ? 55.0F : 18.0F);
        if (hit.getRandom().nextFloat() < 0.06F) {
            hit.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        }
        if (NightmareState.enabled() && hit.getRandom().nextFloat() < 0.15F) {
            hit.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
        }
        if (hit instanceof Player p && skull.getPersistentData().getBoolean(AwakenedWither.DRAIN_TAG)) {
            AwakenedWither.drain(p);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10, 0));
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (AwakenedWither.holdsBack(e.getPlayer())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof Player p && AwakenedWither.holdsBack(p)) {
            e.setCanceled(true);
        }
    }
}
