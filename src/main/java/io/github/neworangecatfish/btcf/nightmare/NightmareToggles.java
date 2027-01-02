package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.ToggleRules;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Nightmare Mode challenge toggles that change the world rules: Buffed Squids, Magic Monsters, No Skybases and Real Time. Each one
 * needs {@code nightmare.enabled} and its own switch (new code, numbers in {@link ToggleRules}).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareToggles {
    private static Boolean forceSquids;
    private static Boolean forceMagic;
    private static Boolean forceSkybases;
    private static Boolean forceRealTime;
    private static Boolean forceNite;
    private static Boolean forceCancer;
    private static Boolean forceHorde;
    private static final List<Pending> PENDING = new ArrayList<>();
    private static int subTick;

    private record Pending(ServerLevel level, BlockPos pos, long due) {}

    private NightmareToggles() {}

    /** Forgets the queued blocks (the server stopped). */
    public static void clearPending() {
        PENDING.clear();
    }

    /** The challenge modes that are on right now, as bits of {@link io.github.neworangecatfish.btcf.core.nightmare.ModeFlags} (only the M.E.A. bit when Nightmare Mode is off). */
    public static int modeMask() {
        int m = io.github.neworangecatfish.btcf.mea.MeaState.enabled() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MEA : 0;
        if (!NightmareState.enabled()) {
            return m;
        }
        m |= BtcfConfig.nightmareBloodmare() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.BLOODMARE : 0;
        m |= NightmareState.totalEclipse() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.TOTAL_ECLIPSE : 0;
        m |= NightmareState.evolvedMobs() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.EVOLVED_MOBS : 0;
        m |= buffedSquids() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.BUFFED_SQUIDS : 0;
        m |= magicMonsters() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MAGIC_MONSTERS : 0;
        m |= nite() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.NITE : 0;
        m |= noSkybases() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.NO_SKYBASES : 0;
        m |= NightmareState.unkillableMobs() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.UNKILLABLE_MOBS : 0;
        m |= NightmareState.moreVariants() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MORE_VARIANTS : 0;
        m |= cancer() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.CANCER_MODE : 0;
        m |= NightmareState.darkStormyNight() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.DARK_STORMY_NIGHT : 0;
        m |= realTime() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.REAL_TIME : 0;
        m |= NightmareState.noHit() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.NO_HIT : 0;
        m |= horde() ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.HORDE_MODE : 0;
        m |= RandomEvents.is(io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event.SLIME_RAIN)
                ? io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.SLIME_RAIN : 0;
        return m;
    }

    public static boolean buffedSquids() {
        return NightmareState.enabled() && (forceSquids != null ? forceSquids : BtcfConfig.nightmareBuffedSquids());
    }

    public static boolean fastVillagers() {
        return BtcfConfig.nightmareFastVillagers(); // owner 2026-12-20: not tied to Nightmare Mode
    }

    public static boolean magicMonsters() {
        return NightmareState.enabled() && (forceMagic != null ? forceMagic : BtcfConfig.nightmareMagicMonsters());
    }

    public static boolean noSkybases() {
        return NightmareState.enabled() && (forceSkybases != null ? forceSkybases : BtcfConfig.nightmareNoSkybases());
    }

    public static boolean realTime() {
        return NightmareState.enabled() && (forceRealTime != null ? forceRealTime : BtcfConfig.nightmareRealTime());
    }

    /** Challenge NITE: hearts and shanks grow with the experience level, mobs grow with world time. */
    public static boolean nite() {
        return forceNite != null ? forceNite : NightmareState.enabled() && BtcfConfig.nightmareNite();
    }

    /** Challenge Cancer Mode: the April Fools chaos rules. */
    public static boolean cancer() {
        return forceCancer != null ? forceCancer : NightmareState.enabled() && BtcfConfig.nightmareCancerMode();
    }

    /** Challenge Horde Mode: every hostile mob knows where the nearest player is. */
    public static boolean horde() {
        return forceHorde != null ? forceHorde : NightmareState.enabled() && BtcfConfig.nightmareHordeMode();
    }

    /** Test hooks for NITE, Cancer Mode and Horde Mode (null = read the config; a forced value works without Nightmare Mode being on, so tests need not touch the global switch). */
    public static void forceModes(Boolean nite, Boolean cancer, Boolean horde) {
        forceNite = nite;
        forceCancer = cancer;
        forceHorde = horde;
    }

    /** Test hooks. */
    public static void force(Boolean squids, Boolean magic, Boolean skybases, Boolean realTime) {
        forceSquids = squids;
        forceMagic = magic;
        forceSkybases = skybases;
        forceRealTime = realTime;
    }

    // ---- Magic Monsters ----

    /** Only witches spawn naturally among the hostile mobs; the Nether and End witch entries only work while the toggle is on. */
    @SubscribeEvent
    public static void spawnGate(MobSpawnEvent.PositionCheck e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        EntityType<?> type = e.getEntity().getType();
        boolean witch = type == EntityType.WITCH;
        var level = e.getLevel().getLevel();
        BlockPos pos = BlockPos.containing(e.getX(), e.getY(), e.getZ());
        if (magicMonsters()) {
            if (ToggleRules.magicDenies(type.getCategory() == MobCategory.MONSTER, witch) && magicLand(e.getLevel(), level, pos)) {
                e.setResult(Event.Result.DENY);
            }
        } else if (witch && (level.dimension() != Level.OVERWORLD
                // Nightmare Mode: without Magic Monsters a witch only spawns near the surface or above it
                || NightmareState.enabled() && e.getY() < level.getSeaLevel() - 5)) {
            e.setResult(Event.Result.DENY);
        }
    }

    /** Magic Monsters replaces the monsters of the overworld's land; oceans, rivers, mushroom fields, Nether and End keep theirs. */
    private static boolean magicLand(net.minecraft.world.level.LevelAccessor access, net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        var biome = access.getBiome(pos);
        return !biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) && !biome.is(net.minecraft.tags.BiomeTags.IS_RIVER)
                && !biome.is(net.minecraft.world.level.biome.Biomes.MUSHROOM_FIELDS);
    }

    /**
     * Magic Monsters: on the overworld's land the witch is the only monster on the spawn list, and its rivers and oceans have
     * no squid.
     */
    @SubscribeEvent
    public static void potentialSpawns(net.minecraftforge.event.level.LevelEvent.PotentialSpawns e) {
        if (!magicMonsters() || !(e.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || level.dimension() != Level.OVERWORLD) {
            return;
        }
        boolean land = magicLand(level, level, e.getPos());
        var list = List.copyOf(e.getSpawnerDataList());
        if (e.getMobCategory() == MobCategory.MONSTER && land) {
            list.forEach(e::removeSpawnerData);
            e.addSpawnerData(new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(EntityType.WITCH, 3, 1, 2));
        } else if (e.getMobCategory() == MobCategory.WATER_CREATURE && !land) {
            list.stream().filter(d -> d.type == EntityType.SQUID).forEach(e::removeSpawnerData);
        }
    }

    // ---- No Skybases ----

    public static boolean isSkybaseBlock(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.WOODEN_FENCES)
                || state.is(BlockTags.FENCE_GATES) || isWoodPiece(state);
    }

    /** BTW's wooden sidings, mouldings and corners. */
    private static boolean isWoodPiece(BlockState state) {
        if (!state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return false;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && BtcfInfo.MOD_ID.equals(id.getNamespace())
                && (id.getPath().contains("siding") || id.getPath().contains("moulding") || id.getPath().contains("corner"));
    }

    @SubscribeEvent
    public static void onNeighbour(BlockEvent.NeighborNotifyEvent e) {
        if (!noSkybases() || !(e.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long due = level.getGameTime() + ToggleRules.FALL_DELAY_TICKS;
        queue(level, e.getPos(), due);
        for (net.minecraft.core.Direction d : e.getNotifiedSides()) {
            queue(level, e.getPos().relative(d), due);
        }
    }

    private static void queue(ServerLevel level, BlockPos pos, long due) {
        if (isSkybaseBlock(level.getBlockState(pos))) {
            PENDING.add(new Pending(level, pos.immutable(), due));
        }
    }

    /** Lets a wood block fall when nothing holds it; returns true if it did. */
    public static boolean checkFall(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isSkybaseBlock(state) || pos.getY() < level.getMinBuildHeight()
                || !FallingBlock.isFree(level.getBlockState(pos.below()))) {
            return false;
        }
        FallingBlockEntity.fall(level, pos, state);
        return true;
    }

    // ---- Real Time ----

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (!PENDING.isEmpty()) {
            List<Pending> due = new ArrayList<>();
            PENDING.removeIf(p -> {
                if (p.level().getGameTime() >= p.due()) {
                    due.add(p);
                    return true;
                }
                return false;
            });
            due.forEach(p -> checkFall(p.level(), p.pos()));
        }
        if (realTime()) {
            tickRealTime(e.getServer().overworld());
        }
    }

    /** Takes back 35 of every 36 clock steps and starts hardmode and the endgame at their world times. */
    public static void tickRealTime(ServerLevel overworld) {
        subTick++;
        boolean cycle = overworld.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT);
        if (cycle && !ToggleRules.clockAdvances(subTick)) {
            overworld.setDayTime(overworld.getDayTime() - 1L);
        }
        int milestone = ToggleRules.realTimeMilestone(overworld.getDayTime());
        if (milestone > 0) {
            WorldProgressData w = WorldProgressData.get(overworld.getServer());
            if (milestone == 2 && !w.witherSummoned) {
                w.witherSummoned = true;
                w.setDirty();
                announce(overworld, "The endgame begins.");
            } else if (milestone >= 1 && !w.netherReached) {
                w.netherReached = true;
                w.setDirty();
                announce(overworld, "Hardmode begins.");
            }
        }
    }

    private static void announce(ServerLevel level, String text) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(text).withStyle(net.minecraft.ChatFormatting.DARK_RED));
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        }
    }
}
