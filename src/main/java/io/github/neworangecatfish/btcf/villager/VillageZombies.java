package io.github.neworangecatfish.btcf.villager;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW villages are lived in by zombie villagers only (CE 3.1.1, the village pieces): each is an adult with its building's
 * profession, stays within 16 blocks of home and waits for a soul urn. BTW puts them inside the houses, out of the sun. 1.20's
 * village templates put many of theirs in the open, where the first morning would burn them, so a village's own do not burn.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class VillageZombies {
    public static final String HOME = "btcf_village_home";
    /** BTW: {@code method_6169(x, y, z, 16)}, the home range. */
    public static final int HOME_RANGE = 16;

    private VillageZombies() {}

    /** Turns a template villager's data into a village zombie villager that knows its home. */
    public static void markAtHome(CompoundTag entity, BlockPos home) {
        CompoundTag data = entity.getCompound("ForgeData");
        data.putLong(HOME, home.asLong());
        entity.put("ForgeData", data);
    }

    public static boolean isFromVillage(Entity entity) {
        return entity instanceof ZombieVillager && entity.getPersistentData().contains(HOME);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !isFromVillage(event.getEntity())) return;
        ZombieVillager zombie = (ZombieVillager) event.getEntity();
        // vanilla's spawn finishing can roll a baby or a chicken mount; BTW's villagers are grown and on foot
        zombie.setBaby(false);
        zombie.stopRiding();
        // the game does not save a home range, so it is set again on every load
        zombie.restrictTo(BlockPos.of(zombie.getPersistentData().getLong(HOME)), HOME_RANGE);
    }
}
