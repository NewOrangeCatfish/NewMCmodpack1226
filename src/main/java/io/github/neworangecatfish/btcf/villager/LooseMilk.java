package io.github.neworangecatfish.btcf.villager;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW villagers do not keep milk: every tick a living villager looks for a loose milk bucket within 1 block (and
 * ready to be picked up), removes it and tosses a fresh one out of its head in the direction it faces, then fires the
 * {@code toss_the_milk} event for the players nearby (read from patched {@code VillagerEntity.checkForLooseMilk};
 * radius of {@code triggerEventForNearbyPlayers} taken as 16, as for the cake). The world event 2265 sound is not ported.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LooseMilk {
    private LooseMilk() {}

    public static final double RADIUS = 16.0;

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Villager v && v.level() instanceof ServerLevel level && v.isAlive()) check(level, v);
    }

    /** Returns true if a milk bucket was tossed. */
    public static boolean check(ServerLevel level, Villager v) {
        boolean tossed = false;
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, v.getBoundingBox().inflate(1.0))) {
            if (loose.hasPickUpDelay() || loose.isRemoved() || !loose.getItem().is(Items.MILK_BUCKET)) continue;
            loose.discard();
            double yawRad = v.getYRot() / 180.0F * (float) Math.PI;
            double pitchRad = v.getXRot() / 180.0F * (float) Math.PI;
            ItemEntity out = new ItemEntity(level, v.getX(), v.getY() - 0.3 + v.getEyeHeight(), v.getZ(), new ItemStack(Items.MILK_BUCKET));
            double speed = 0.2;
            double vx = -Math.sin(yawRad) * Math.cos(pitchRad) * speed;
            double vz = Math.cos(yawRad) * Math.cos(pitchRad) * speed;
            double vy = -Math.sin(pitchRad) * speed + 0.2;
            double scatter = 0.02 * v.getRandom().nextFloat();
            double angle = v.getRandom().nextFloat() * (float) Math.PI * 2;
            out.setDeltaMovement(vx + Math.cos(angle) * scatter, vy + 0.25, vz + Math.sin(angle) * scatter);
            out.setPickUpDelay(10);
            level.addFreshEntity(out);
            BtcfAdvancementApi.fireNear(level, v.blockPosition(), RADIUS, "toss_the_milk", Map.of());
            tossed = true;
        }
        return tossed;
    }
}
