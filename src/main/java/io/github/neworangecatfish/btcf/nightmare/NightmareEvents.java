package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.worldgen.SpawnCaps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode wiring (config {@code nightmare.enabled}, default off): night start, stage and Blood Moon refresh,
 * mob cap by stage, stage-scaled stats for new mobs, dragon kill as a world milestone.
 * Ideas and numbers from Nightmare Mode by elmi2305 (MIT), written new for 1.20.1.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareEvents {
    /** Vanilla BTW cap when Nightmare Mode is off or its cap has been taken back. */
    public static final int BASE_MONSTER_CAP = SpawnCaps.MONSTER_CAP;

    private NightmareEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent e) {
        MinecraftServer server = e.getServer();
        if (!NightmareState.enabled()) {
            return;
        }
        ServerLevel overworld = server.overworld();
        if (overworld.getGameTime() < 20 && overworld.getDayTime() < 1000) {
            startAtNight(overworld);
        }
        NightmareState.refresh(server);
        applyCap(NightmareState.stage());
    }

    /** A new Nightmare world starts at night. */
    public static void startAtNight(ServerLevel overworld) {
        overworld.setDayTime(NightmareRules.START_TIME);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer() == null || e.getServer().getTickCount() % 32 != 0) {
            return;
        }
        if (!NightmareState.enabled()) {
            if (MobCategory.MONSTER.getMaxInstancesPerChunk() != BASE_MONSTER_CAP) {
                applyCapValue(BASE_MONSTER_CAP);
            }
            return;
        }
        if (NightmareState.refresh(e.getServer())) {
            applyCap(NightmareState.stage());
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || e.loadedFromDisk() || !(e.getEntity() instanceof LivingEntity mob)
                || !NightmareState.enabled()) {
            return;
        }
        NightmareMobs.apply(mob, NightmareState.stage().progress(), NightmareState.bloodMoon());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon && !e.getEntity().level().isClientSide && e.getEntity().getServer() != null) {
            markDragonDefeated(e.getEntity().getServer());
        }
    }

    /** The dragon kill is stored whether or not Nightmare Mode is on, so switching it on later sees it. */
    public static void markDragonDefeated(MinecraftServer server) {
        WorldProgressData w = WorldProgressData.get(server);
        if (!w.dragonDefeated) {
            w.dragonDefeated = true;
            w.setDirty();
        }
    }

    public static boolean applyCap(NightmareStage stage) {
        return applyCapValue(NightmareRules.mobCap(stage));
    }

    private static boolean applyCapValue(int wanted) {
        return SpawnCaps.setMax(MobCategory.MONSTER, MobCategory.MONSTER.getMaxInstancesPerChunk(), wanted);
    }
}
