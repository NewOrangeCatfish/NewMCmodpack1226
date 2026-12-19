package io.github.neworangecatfish.btcf.villager;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.fx.BtcfFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * BTW VillagerEntity.checkForLooseMilk (re-read from the patch bytecode): every tick a living villager looks at the dropped
 * items within one block; a milk bucket (item id == MILK_BUCKET, no pickup delay) is removed and a fresh milk bucket is
 * tossed out of the villager's head the way it looks (it refuses the milk: "toss the milk"). Both item references in the
 * bytecode are the same constant, so the item is thrown back, not eaten. Effect 2265, and every player nearby gets the
 * `toss_the_milk` event. Not read: the extra-data rule `profession 2 and trade level 5` of the effect; only possessed
 * villagers send 1 here. The thrown bucket falls back within a block and is tossed again after its pickup delay.
 */
public final class LooseMilk {
    private LooseMilk() {}

    public static final double NEARBY_PLAYER_RADIUS = 16.0; // inferred: BTW's nearby-player radius was not read

    public static boolean isMilk(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET);
    }

    public static void check(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level) || !villager.isAlive()) return;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, villager.getBoundingBox().inflate(1.0).move(0, 0.0, 0), i -> !i.hasPickUpDelay() && !i.isRemoved() && isMilk(i.getItem()))) {
            item.discard();
            ItemEntity bucket = new ItemEntity(level, villager.getX(), villager.getY() - 0.3 + villager.getEyeHeight(), villager.getZ(), new ItemStack(Items.MILK_BUCKET));
            double f = 0.2;
            double yaw = Math.toRadians(villager.getYRot());
            double pitch = Math.toRadians(villager.getXRot());
            double angle = level.random.nextFloat() * Math.PI * 2.0;
            double spread = 0.02 * level.random.nextFloat();
            bucket.setDeltaMovement(-Math.sin(yaw) * Math.cos(pitch) * f + Math.cos(angle) * spread,
                    -Math.sin(pitch) * f + 0.2 + 0.25,
                    Math.cos(yaw) * Math.cos(pitch) * f + Math.sin(angle) * spread);
            bucket.setPickUpDelay(10);
            level.addFreshEntity(bucket);
            level.levelEvent(BtcfFx.TOSS_THE_MILK, villager.blockPosition(), Possession.isPossessed(villager) ? 1 : 0);
            BtcfAdvancementApi.fireNear(level, villager.blockPosition(), NEARBY_PLAYER_RADIUS, "toss_the_milk", BtcfAdvancementApi.facts());
        }
    }
}
