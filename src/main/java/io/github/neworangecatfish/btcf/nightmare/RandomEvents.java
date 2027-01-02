package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules;
import io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What Nightmare Mode's Random Events do (nm013; schedule in {@link RandomEventRules}): the announcement and weather when one
 * starts, Spider Rain, Slime Rain and Jelly Slimes. Great Harvest is in the crop block, Hell in {@link HellEvents}. Read from
 * Nightmare Mode 1.1.6 (elmi2305, MIT; new code, its event messages).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class RandomEvents {
    /** Set on a slime that spawned during Jelly Slimes or an eclipse; it grows when it joins. Split halves never carry it. */
    private static final String JELLY = "btcf_nm_jelly";

    private RandomEvents() {}

    /** Announces a new event and sets its weather. */
    public static void start(MinecraftServer server, Event event) {
        ServerLevel overworld = server.overworld();
        switch (event) {
            case SLIME_RAIN -> {
                overworld.setWeatherParameters(0, 12000, true, false);
                announce(server, ChatFormatting.GREEN, "The air feels thick with Slime...", "Slimes will spawn naturally");
            }
            case GREAT_HARVEST -> {
                overworld.setWeatherParameters(12000, 0, false, false);
                announce(server, ChatFormatting.GOLD, "The soil feels richer...", "Crops will grow faster today");
            }
            case SPIDER_RAIN -> {
                if (!overworld.getLevelData().isRaining()) {
                    overworld.setWeatherParameters(0, 12000, true, false);
                }
                announce(server, ChatFormatting.GRAY, "The Spiders awaken...", "More Spiders will spawn tonight");
            }
            default -> {
            }
        }
    }

    private static void announce(MinecraftServer server, ChatFormatting color, String title, String info) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(title).withStyle(color, ChatFormatting.BOLD), false);
        server.getPlayerList().broadcastSystemMessage(Component.literal(info), false);
    }

    /** True while the running event is this one and Nightmare Mode is on. */
    public static boolean is(Event event) {
        return NightmareState.enabled() && NightmareState.randomEvent() == event;
    }

    /** Spider Rain: swaps a new zombie, skeleton or creeper for a spider (two times in three). Returns the spider, or null. */
    public static Spider spiderInstead(Mob mob, ServerLevel level, int roll3) {
        EntityType<?> type = mob.getType();
        if (type != EntityType.ZOMBIE && type != EntityType.SKELETON && type != EntityType.CREEPER
                || !RandomEventRules.becomesSpider(roll3)) {
            return null;
        }
        Spider spider = pickSpider(level, mob);
        if (spider != null) {
            spider.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
            spider.finalizeSpawn(level, level.getCurrentDifficultyAt(spider.blockPosition()), MobSpawnType.EVENT, null, null);
            level.addFreshEntityWithPassengers(spider);
        }
        return spider;
    }

    private static Spider pickSpider(ServerLevel level, Mob like) {
        EntityType<? extends Spider> type = EntityType.SPIDER;
        if (NightmareState.moreVariants()) {
            type = switch (like.getRandom().nextInt(4)) {
                case 1 -> io.github.neworangecatfish.btcf.mob.BtcfMobs.JUNGLE_SPIDER.get();
                case 2 -> io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_SPIDER.get();
                case 3 -> io.github.neworangecatfish.btcf.mob.BtcfMobs.BLACK_WIDOW.get();
                default -> EntityType.SPIDER;
            };
        }
        return type.create(level);
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (e.getLevel().isClientSide() || !NightmareState.enabled()
                || e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION
                && e.getSpawnType() != MobSpawnType.SPAWNER && e.getSpawnType() != MobSpawnType.SPAWN_EGG) {
            return;
        }
        Mob mob = e.getEntity();
        if (mob instanceof Slime && !(mob instanceof io.github.neworangecatfish.btcf.mite.MiteMob) && (is(Event.JELLY_SLIMES) || NightmareState.eclipse()
                || NightmareState.evolvedMobs() && mob.getRandom().nextInt(8) == 0)) {
            mob.getPersistentData().putBoolean(JELLY, true);
            return;
        }
        if (is(Event.SPIDER_RAIN) && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION && e.getLevel() instanceof ServerLevel level
                && spiderInstead(mob, level, mob.getRandom().nextInt(3)) != null) {
            e.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && !e.loadedFromDisk() && e.getEntity() instanceof Slime slime
                && slime.getPersistentData().getBoolean(JELLY)) {
            slime.getPersistentData().remove(JELLY);
            grow(slime, slime.getRandom().nextInt(5));
        }
    }

    /** A jelly slime: eclipsed and 0 to 4 sizes bigger. */
    public static void grow(Slime slime, int extra) {
        slime.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
        slime.setSize(slime.getSize() + extra, true);
    }

    /** Slime Rain: slimes may spawn on any solid ground the rain falls on. */
    @SubscribeEvent
    public static void onPlacement(MobSpawnEvent.SpawnPlacementCheck e) {
        if (e.getEntityType() == EntityType.SLIME && is(Event.SLIME_RAIN) && e.getLevel() instanceof ServerLevel level
                && slimeRainAllows(level, e.getPos())) {
            e.setResult(Result.ALLOW);
        }
    }

    public static boolean slimeRainAllows(ServerLevel level, BlockPos pos) {
        return level.isRainingAt(pos) && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), EntityType.SLIME);
    }
}
