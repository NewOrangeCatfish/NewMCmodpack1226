package io.github.neworangecatfish.btcf.death;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.death.DeathItemRules;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW: what a player drops on death does not despawn after five minutes, see {@link DeathItemRules}. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class DeathItemLifetime {
    public static final String TAG = "btcf_death_item";
    /** How often a kept item asks again whether its time is up. */
    public static final int RECHECK_TICKS = 1200;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) {
            return;
        }
        for (ItemEntity item : e.getDrops()) {
            mark(item, p);
        }
    }

    /** Remembers whose death dropped {@code item}. Call before the death is counted in the player's statistics. */
    public static void mark(ItemEntity item, ServerPlayer p) {
        long now = p.getServer().overworld().getGameTime();
        BtcfPlayerData data = BtcfPlayerData.get(p);
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", p.getUUID());
        tag.putInt("deaths", deaths(p));
        tag.putLong("graceEnds", DeathItemRules.graceEnds(now, data == null ? 0L : data.lastAssignTime));
        item.getPersistentData().put(TAG, tag);
        item.lifespan = RECHECK_TICKS;
    }

    private static int deaths(ServerPlayer p) {
        return p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
    }

    @SubscribeEvent
    public static void onExpire(ItemExpireEvent e) {
        ItemEntity item = e.getEntity();
        if (!item.getPersistentData().contains(TAG)) {
            return;
        }
        MinecraftServer server = item.getServer();
        if (server == null) {
            return;
        }
        CompoundTag tag = item.getPersistentData().getCompound(TAG);
        UUID owner = tag.getUUID("owner");
        ServerPlayer p = server.getPlayerList().getPlayer(owner);
        // an owner who is away has not died since leaving
        boolean gone = p != null && DeathItemRules.expired(server.overworld().getGameTime(), tag.getLong("graceEnds"),
                tag.getInt("deaths"), deaths(p), DifficultyData.current(server).getInt("DeathCountForItemDespawn"));
        if (!gone) {
            e.setExtraLife(RECHECK_TICKS);
            e.setCanceled(true);
        }
    }

    private DeathItemLifetime() {}
}
