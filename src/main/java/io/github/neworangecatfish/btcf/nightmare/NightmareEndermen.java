package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * When Nightmare Mode's Endermen turn on a player who never looked at them (ideas and numbers from Nightmare Mode 1.1.6 by
 * elmi2305, MIT; new code): standing within 3.25 blocks wears their patience out (45 ticks, then at most 30), and a carved
 * pumpkin on the head angers them from 64 blocks.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareEndermen {
    private static final String PATIENCE = "btcf_nm_patience";
    public static final int PATIENCE_START = 45;
    public static final int PATIENCE_MAX = 30;
    public static final double CLOSE = 3.25;
    public static final double PUMPKIN_RANGE = 64.0;

    private NightmareEndermen() {}

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof EnderMan man) || man.level().isClientSide() || !NightmareState.enabled() || !man.isAlive()
                || man.isNoAi() || man.getTarget() != null) {
            return;
        }
        Player close = man.level().getNearestPlayer(man.getX(), man.getY(), man.getZ(), CLOSE, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        step(man, close);
        if (man.getTarget() == null && man.tickCount % 10 == 0) {
            Player far = man.level().getNearestPlayer(man.getX(), man.getY(), man.getZ(), PUMPKIN_RANGE, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
            if (far != null && far.getItemBySlot(EquipmentSlot.HEAD).is(Blocks.CARVED_PUMPKIN.asItem())) {
                man.setTarget(far);
            }
        }
    }

    /** One tick of patience, with the player standing close (or null when none does). */
    public static void step(EnderMan man, Player close) {
        var data = man.getPersistentData();
        int patience = data.contains(PATIENCE) ? data.getInt(PATIENCE) : PATIENCE_START;
        if (close == null) {
            data.putInt(PATIENCE, Math.min(patience + 1, PATIENCE_MAX));
            return;
        }
        patience--;
        if (patience <= 0) {
            patience = 0;
            man.setTarget(close);
        }
        data.putInt(PATIENCE, patience);
    }
}
