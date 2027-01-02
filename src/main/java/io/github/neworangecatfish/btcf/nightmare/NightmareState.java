package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Server-side Nightmare Mode state: the current stage and event flags. Refreshed every 32 ticks by
 * {@link NightmareEvents}; mob scaling reads it when a mob spawns. Tests may force values with the {@code force*} methods.
 */
public final class NightmareState {
    private static volatile NightmareStage stage = NightmareStage.PRE_HARDMODE;
    private static volatile boolean bloodMoon;
    private static volatile boolean eclipse;
    private static volatile boolean hell;
    private static volatile boolean night;
    private static volatile io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event randomEvent =
            io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event.NONE;
    private static volatile Boolean forcedEnabled;
    /** Tests switch the random skeleton to wither skeleton swap off so a spawned skeleton stays the entity they hold. */
    public static volatile boolean witherSwapEnabled = true;
    /** Deep overworld skeletons may turn into wither skeletons (Nightmare and M.E.A.). GameTests switch it off, since their arena lies far below Y 30. */
    public static volatile boolean undergroundWitherEnabled = true;
    /** Tests switch the random skeleton variant roll off. */
    public static volatile boolean skeletonVariantsEnabled = true;
    /** Tests switch the zombie loadout and swap roll off (they call {@code ZombieVariants.onSpawn} directly). */
    public static volatile boolean zombieVariantsEnabled = true;

    public static boolean zombieVariants() {
        return zombieVariantsEnabled && BtcfConfig.nightmareZombieVariants();
    }

    /** Radius of the last creeper blast Nightmare Mode set (read by tests). */
    public static volatile float lastCreeperBlast;

    private NightmareState() {}

    public static boolean enabled() {
        Boolean f = forcedEnabled;
        return f != null ? f : BtcfConfig.nightmareEnabled();
    }

    private static volatile Boolean forcedMoreVariants;

    /** Challenge More Variants: jungle, supercritical and lightning skeletons, Nitro and Gel creepers may spawn. */
    public static boolean moreVariants() {
        Boolean f = forcedMoreVariants;
        return (f != null ? f : BtcfConfig.nightmareMoreVariants()) || NightmareToggles.cancer();
    }

    private static volatile Boolean forcedEvolved;
    private static volatile Boolean forcedUnkillable;

    /** Challenge Evolved Mobs: variants spawn at any world stage. */
    public static boolean evolvedMobs() {
        Boolean f = forcedEvolved;
        return f != null ? f : BtcfConfig.nightmareEvolvedMobs();
    }

    /** Challenge Unkillable Mobs: no melee damage to monsters. */
    public static boolean unkillableMobs() {
        Boolean f = forcedUnkillable;
        return f != null ? f : BtcfConfig.nightmareUnkillableMobs();
    }

    public static void forceChallenges(Boolean evolved, Boolean unkillable) {
        forcedEvolved = evolved;
        forcedUnkillable = unkillable;
    }

    private static volatile Boolean forcedRegen;

    public static boolean mobRegen() {
        Boolean f = forcedRegen;
        return f != null ? f : BtcfConfig.nightmareMobRegen();
    }

    public static void forceMobRegen(Boolean value) {
        forcedRegen = value;
    }

    private static volatile Boolean forcedPerfect;
    private static volatile Boolean forcedArmor;
    private static volatile Boolean forcedTotalEclipse;

    public static boolean perfectStart() {
        Boolean f = forcedPerfect;
        return f != null ? f : BtcfConfig.nightmarePerfectStart();
    }

    public static boolean extraArmor() {
        Boolean f = forcedArmor;
        return f != null ? f : BtcfConfig.nightmareExtraArmor();
    }

    public static boolean totalEclipse() {
        Boolean f = forcedTotalEclipse;
        return f != null ? f : BtcfConfig.nightmareTotalEclipse();
    }

    private static volatile Boolean forcedStormy;
    private static volatile Boolean forcedNoHit;

    public static boolean darkStormyNight() {
        Boolean f = forcedStormy;
        return f != null ? f : BtcfConfig.nightmareDarkStormyNight();
    }

    public static boolean noHit() {
        Boolean f = forcedNoHit;
        return f != null ? f : BtcfConfig.nightmareNoHit();
    }

    public static void forceChallenges2(Boolean darkStormy, Boolean noHit) {
        forcedStormy = darkStormy;
        forcedNoHit = noHit;
    }

    public static void forceQol(Boolean perfect, Boolean armor, Boolean totalEclipse) {
        forcedPerfect = perfect;
        forcedArmor = armor;
        forcedTotalEclipse = totalEclipse;
    }

    public static void forceMoreVariants(Boolean value) {
        forcedMoreVariants = value;
    }

    public static NightmareStage stage() {
        return stage;
    }

    public static boolean bloodMoon() {
        return bloodMoon;
    }

    public static boolean eclipse() {
        return eclipse;
    }

    /** The Hell event: night of every 100th day. */
    public static boolean hell() {
        return hell;
    }

    /** Stage from the milestones stored with the world. */
    public static NightmareStage stageOf(MinecraftServer server) {
        WorldProgressData w = WorldProgressData.get(server);
        return NightmareStage.of(w.netherReached, w.witherSummoned || w.endReached, w.dragonDefeated);
    }

    /** Recomputes stage and event flags from the world. Returns true when the stage changed. */
    public static boolean refresh(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        NightmareStage next = stageOf(server);
        boolean changed = next != stage;
        stage = next;
        long t = overworld.getDayTime();
        boolean wasBlood = bloodMoon;
        boolean wasEclipse = eclipse;
        boolean wasNight = night;
        bloodMoon = NightmareRules.isBloodMoon(next, overworld.dimension() == Level.OVERWORLD, t, overworld.getMoonPhase(), BtcfConfig.nightmareBloodmare());
        eclipse = totalEclipse() ? NightmareRules.isTotalEclipse(t) : NightmareRules.isEclipse(next, t);
        var was = randomEvent;
        randomEvent = io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.at(next, t);
        if (randomEvent != was && enabled()) {
            RandomEvents.start(server, randomEvent);
        }
        boolean wasHell = hell;
        hell = NightmareRules.isHell(next, t);
        if (hell && !wasHell) {
            server.getPlayerList().broadcastSystemMessage(
                    net.minecraft.network.chat.Component.literal("The air feels warmer... Hell will break loose tonight").withStyle(net.minecraft.ChatFormatting.DARK_RED), false);
        }
        if (hell && overworld.getLevelData().isRaining()) {
            overworld.setWeatherParameters(12000, 0, false, false); // Hell clears the rain
        }
        night = NightmareRules.isNight(t);
        bloodMoonWeather(overworld);
        NightmareAdvancements.fire(server, io.github.neworangecatfish.btcf.core.nightmare.AdvancementEvents.eventsFor(wasNight, night, wasBlood, bloodMoon, wasEclipse, eclipse, wasHell, hell, next.progress()));
        return changed;
    }

    /** A Blood Moon is a thunderstorm for the night. */
    public static void bloodMoonWeather(ServerLevel overworld) {
        if (bloodMoon && !(overworld.getLevelData().isRaining() && overworld.getLevelData().isThundering())) {
            overworld.setWeatherParameters(0, 12000, true, true);
        }
    }

    public static void forceEnabled(Boolean value) {
        forcedEnabled = value;
    }

    /** The Random Event running now. */
    public static io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event randomEvent() {
        return randomEvent;
    }

    public static void forceEvent(io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event event) {
        randomEvent = event;
    }

    public static void forceHell(boolean on) {
        hell = on;
    }

    public static void force(NightmareStage s, boolean blood, boolean eclipseOn) {
        hell = false;
        randomEvent = io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event.NONE;
        // never no stage at all: every mob that joins reads it
        stage = s == null ? NightmareStage.PRE_HARDMODE : s;
        bloodMoon = blood;
        eclipse = eclipseOn;
    }
}
