package io.github.neworangecatfish.btcf.villager;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Game-bus and mod-bus wiring of the villager system. */
public final class VillagerEvents {
    private VillagerEvents() {}

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Game {
        @SubscribeEvent
        public static void reloadListeners(AddReloadListenerEvent event) {
            event.addListener(TradeManager.INSTANCE);
        }

        /** BTW removes the vanilla villager: every vanilla villager that joins a level becomes a BTW villager (same data, same uuid). */
        @SubscribeEvent
        public static void replaceVanillaVillager(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide() || event.getEntity().getType() != EntityType.VILLAGER
                    || !(event.getLevel() instanceof ServerLevel level) || !BtcfVillagers.VILLAGER.isPresent()) {
                return;
            }
            Villager old = (Villager) event.getEntity();
            event.setCanceled(true);
            // The copy is taken one tick later: vanilla code (curing a zombie villager, breeding) keeps editing the
            // cancelled entity after addFreshEntity returns (trades, gossip, xp, effects), and those edits must survive.
            level.getServer().tell(new TickTask(level.getServer().getTickCount() + 1, () -> {
                BtcfVillager replacement = BtcfVillagers.VILLAGER.get().create(level);
                if (replacement == null) {
                    return;
                }
                replacement.load(old.saveWithoutId(new CompoundTag()));
                level.addFreshEntity(replacement);
            }));
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(BtcfVillagers.VILLAGER.get(), Villager.createAttributes().build());
        }
    }
}
