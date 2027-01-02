package io.github.neworangecatfish.btcf.config;

import java.util.function.Supplier;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Forge configuration for the 14 BTW CE options listed in data/player-systems.json (`config_options`).
 * BTW groups them as general / client / server. Mapping to Forge config types:
 * <ul>
 *   <li>{@code general.*} goes to {@code btcf-common.toml} (COMMON: loaded before the world, readable anywhere).</li>
 *   <li>{@code client.*} goes to {@code btcf-client.toml} (CLIENT).</li>
 *   <li>{@code server.*} goes to the world's {@code serverconfig/btcf-server.toml} (SERVER: per world, synced to clients).
 *       It only exists once a server is running; the getters answer with the default before that.</li>
 * </ul>
 * Option names and defaults are BTW's (CC BY 4.0 data). Value ranges for the two ints are inferred, not read from BTW.
 * The 57 difficulty parameters are NOT here: they belong to the core rules (M1).
 */
public final class BtcfConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec SERVER_SPEC;

    // general
    private static final ForgeConfigSpec.BooleanValue HARDCORE_BUOY;
    private static final ForgeConfigSpec.BooleanValue DISABLE_END_TEXT;
    private static final ForgeConfigSpec.BooleanValue DISABLE_GEAR_BOX_POWER_DRAIN;
    private static final ForgeConfigSpec.BooleanValue INCREASE_GHAST_SPAWNS;
    private static final ForgeConfigSpec.BooleanValue INCREASE_LARGE_BIOME_HCS;
    private static final ForgeConfigSpec.BooleanValue ENABLE_SNOW_REWORK;
    // client
    private static final ForgeConfigSpec.BooleanValue USE_HARDCORE_HEARTS_IN_SURVIVAL;
    private static final ForgeConfigSpec.IntValue NAUSEA_STRENGTH;
    private static final ForgeConfigSpec.BooleanValue SHOW_STATUS_WORDS;
    private static final ForgeConfigSpec.BooleanValue SHOW_DATE_TIMER;
    private static final ForgeConfigSpec.BooleanValue BLOODMOON_COLORS;
    private static final ForgeConfigSpec.BooleanValue BLOOD_MOON_HELPER;
    private static final ForgeConfigSpec.BooleanValue SHOW_REAL_TIMER;
    private static final ForgeConfigSpec.BooleanValue SHOW_CONFIG_ON_HUD;
    private static final ForgeConfigSpec.BooleanValue POTION_PARTICLES;
    private static final ForgeConfigSpec.BooleanValue FULL_BRIGHT;
    private static final ForgeConfigSpec.BooleanValue CLASSIC_TITLE_SCREEN;
    private static final ForgeConfigSpec.BooleanValue ADVANCEMENTS_BTW_TABS_ONLY;
    // server
    private static final ForgeConfigSpec.IntValue ENABLE_HARDCORE_PLAYER_NAMES;
    private static final ForgeConfigSpec.BooleanValue INITIAL_SPAWN_IS_HARDCORE;
    private static final ForgeConfigSpec.BooleanValue ALWAYS_SPAWN_TOGETHER;
    private static final ForgeConfigSpec.IntValue HARDMODE_WARNING_DAYS;
    private static final ForgeConfigSpec.BooleanValue GIVE_STARTER_GUIDE;
    private static final ForgeConfigSpec.IntValue MAX_PLAYERS_PER_HARDCORE_SPAWN_LOCATION;
    private static final ForgeConfigSpec.BooleanValue BTW_MINING;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_ENABLED;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_BLOODMARE;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_DEATH_EXPLOSION;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_MORE_VARIANTS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_EVOLVED_MOBS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_UNKILLABLE_MOBS;
    private static final ForgeConfigSpec.BooleanValue ENDFIGHT_ELEMENTAL_ENABLED;
    private static final ForgeConfigSpec.DoubleValue ENDFIGHT_HEALTH_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue ENDFIGHT_TOUGHNESS_PER_PLAYER;
    private static final ForgeConfigSpec.BooleanValue ENDFIGHT_KEEP_LOOT;
    private static final ForgeConfigSpec.IntValue ENDFIGHT_EXTRA_CRYSTALS;
    private static final ForgeConfigSpec.BooleanValue ENDFIGHT_EMPEROR_RULES;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_TOTAL_ECLIPSE;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_MOB_REGEN;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_ZOMBIE_VARIANTS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_PERFECT_START;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_EXTRA_ARMOR;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_DARK_STORMY_NIGHT;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_NO_HIT;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_FISHING_ALERTS;
    private static final ForgeConfigSpec.BooleanValue MEA_ENABLED;
    private static final ForgeConfigSpec.BooleanValue MITE_ENABLED;
    private static final ForgeConfigSpec.BooleanValue MITE_WIGHT_DRAINS_LEVELS;
    private static final ForgeConfigSpec.BooleanValue MEA_DRIED_CRYSTALS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_BUFFED_SQUIDS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_FAST_VILLAGERS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_MAGIC_MONSTERS;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_NO_SKYBASES;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_REAL_TIME;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_NITE;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_CANCER_MODE;
    private static final ForgeConfigSpec.BooleanValue NIGHTMARE_HORDE_MODE;
    private static final ForgeConfigSpec.BooleanValue CANCER_WARPED_RENDERING;
    private static final ForgeConfigSpec.BooleanValue CANCER_MENU;
    private static final ForgeConfigSpec.BooleanValue FEAR_VIGNETTE;
    private static final ForgeConfigSpec.DoubleValue MOT_UP_SPEED;
    private static final ForgeConfigSpec.DoubleValue MOT_DOWN_SPEED;
    private static final ForgeConfigSpec.BooleanValue MOT_PLAYER_AFFECTED;
    private static final ForgeConfigSpec.BooleanValue ENABLE_LOCAL_CHAT;
    private static final ForgeConfigSpec.IntValue LOCAL_CHAT_RANGE;

    static {
        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        c.push("general");
        HARDCORE_BUOY = c.comment("Hardcore buoy: btcf items that BTW does not mark buoyant sink in water, neutral ones hang (BTW general.hardcore-buoy). Off: vanilla item floating.")
                .define("hardcore-buoy", true);
        DISABLE_END_TEXT = c.comment("Skip the vanilla End poem and credits (BTW general.disable-end-text).")
                .define("disable-end-text", true);
        DISABLE_GEAR_BOX_POWER_DRAIN = c.comment("Gear boxes do not drain mechanical power (BTW general.disable-gear-box-power-drain).")
                .define("disable-gear-box-power-drain", false);
        INCREASE_GHAST_SPAWNS = c.comment("About three times as many ghasts in the Nether: spawn weight x3 and an easier spawn roll (BTW general.increase-ghast-spawns; factor inferred).")
                .define("increase-ghast-spawns", false);
        INCREASE_LARGE_BIOME_HCS = c.comment("Hardcore spawn radius is multiplied by 4 on large-biome worlds (BTW general.increase-large-biome-HCS).")
                .define("increase-large-biome-HCS", true);
        ENABLE_SNOW_REWORK = c.comment("Snow rework: snow layers pile up while it snows and melt one layer at a time in light; off = vanilla whole-block melt (BTW general.enable-snow-rework).")
                .define("enable-snow-rework", false);
        c.pop();
        COMMON_SPEC = c.build();

        ForgeConfigSpec.Builder cl = new ForgeConfigSpec.Builder();
        cl.push("client");
        USE_HARDCORE_HEARTS_IN_SURVIVAL = cl.comment("Draw hardcore hearts in survival mode too, not only in hardcore worlds (BTW client.use-hardcore-hearts-in-survival).")
                .define("use-hardcore-hearts-in-survival", true);
        NAUSEA_STRENGTH = cl.comment("Strength of the nausea screen wobble, 0 = off, 3 = vanilla, 10 about 3.3 times (BTW client.nausea-strength; range and scale inferred).")
                .defineInRange("nausea-strength", 3, 0, 10);
        SHOW_STATUS_WORDS = cl.comment("Show the status words (Peckish, Hurt, Dread, Plump...) right above the hotbar like BTW.")
                .define("show-status-words", true);
        SHOW_DATE_TIMER = cl.comment("Show the day or night number and the game clock (and the Blood Moon countdown on a Nightmare Mode world) above the hotbar.")
                .define("show-date-timer", true);
        SHOW_REAL_TIMER = cl.comment("Also show the real time played (days:hours:minutes:seconds) under the date.")
                .define("show-real-timer", false);
        SHOW_CONFIG_ON_HUD = cl.comment("Nightmare Mode quality of life Config on HUD: a line of short letters above the hotbar for the challenge modes the server runs (BM Bloodmare, TE Total Eclipse, EM Evolved Mobs, BS Buffed Squids, MM Magic Monsters, NITE, NS No Skybases, UM Unkillable Mobs, MV More Variants, CM Cancer Mode, DSN Dark Stormy Night, RT Real Time, HM Horde Mode, NoHit).")
                .define("show-config-on-hud", true);
        BLOODMOON_COLORS = cl.comment("Nightmare Mode Bloodmoon Colors: tint the screen red during a Blood Moon.")
                .define("bloodmoon-colors", true);
        BLOOD_MOON_HELPER = cl.comment("Nightmare Mode Blood Moon Helper: show when the next Blood Moon is, with the date.")
                .define("blood-moon-helper", true);
        POTION_PARTICLES = cl.comment("Nightmare Mode quality of life Potion Particles: false hides the swirling particles that potion effects put around living things (yours and others').")
                .define("potion-particles", true);
        CANCER_WARPED_RENDERING = cl.comment("Nightmare Mode Cancer Mode: mobs and players are drawn bent, flipped and wobbling for a few seconds at a time (the add-on's AprilFoolsWarpedRendering). Only does something while the server runs Cancer Mode.")
                .define("cancer-warped-rendering", true);
        MOT_UP_SPEED = cl.comment("Master of Time: the world speed the speed up key sets (default key B), as a multiplier of normal (1.01 to 250). Also set with /tickkeys up <value>.")
                .defineInRange("master-of-time-up-speed", 10.0, 1.01, 250.0);
        MOT_DOWN_SPEED = cl.comment("Master of Time: the world speed the slow down key sets (default key V), as a multiplier of normal (0.01 to 0.99). Also set with /tickkeys down <value>.")
                .defineInRange("master-of-time-down-speed", 0.25, 0.01, 0.99);
        MOT_PLAYER_AFFECTED = cl.comment("Master of Time: your own game speed follows the world speed (true, as in the add-on) or stays normal while the world speeds up or slows down. A frozen world never freezes you.")
                .define("master-of-time-player-affected", true);
        FULL_BRIGHT = cl.comment("Nightmare Mode quality of life Full Bright: the light map always uses full gamma. It does not bypass gloom, which is a gameplay effect and not a light level.")
                .define("full-bright", false);
        CANCER_MENU = cl.comment("Nightmare Mode Cancer Mode look for the title screen, and its two buttons on the world list. The game sets this itself to match the last world you were in; a server's own setting cannot be read before joining.")
                .define("cancer-menu", false);
        CLASSIC_TITLE_SCREEN = cl.comment("Old Minecraft / Better Than Wolves look for the title screen: tiled dirt background instead of the rotating panorama, and Ice and Fire's custom main menu (the book) is switched off.")
                .define("classic-title-screen", true);
        ADVANCEMENTS_BTW_TABS_ONLY = cl.comment("The advancement screen shows only this mod's tabs (Getting Started, The Iron Age, Automation, End Game, Extras), in that order, like BTW's achievement screen. Turn off to also list vanilla and other mods' tabs (Ice and Fire, Create, ...).")
                .define("advancements-btw-tabs-only", true);
        FEAR_VIGNETTE = cl.comment("Nightmare Mode: fear darkens the edges of the screen, pulsing when it is high (the add-on's RenderVignette). Off: the vanilla edge shading.")
                .define("fear-vignette", true);
        cl.pop();
        CLIENT_SPEC = cl.build();

        ForgeConfigSpec.Builder s = new ForgeConfigSpec.Builder();
        s.push("server");
        ENABLE_HARDCORE_PLAYER_NAMES = s.comment("Hardcore player names mode: 0 = vanilla name tags, 1 and 2 hide the name tag over other players (BTW server.enable-hardcore-player-names; 0 to 2 inferred).")
                .defineInRange("enable-hardcore-player-names", 2, 0, 2);
        INITIAL_SPAWN_IS_HARDCORE = s.comment("The first spawn of a player already uses hardcore spawn rules (BTW server.initial-spawn-is-hardcore).")
                .define("initial-spawn-is-hardcore", false);
        ALWAYS_SPAWN_TOGETHER = s.comment("Players respawn near each other even after the Nether was reached (BTW server.always-spawn-together).")
                .define("always-spawn-together", false);
        MAX_PLAYERS_PER_HARDCORE_SPAWN_LOCATION = s.comment("Most players that share one hardcore spawn location (BTW server.max-players-per-hardcore-spawn-location).")
                .defineInRange("max-players-per-hardcore-spawn-location", 4, 1, 1000);
        HARDMODE_WARNING_DAYS = s.comment("Days between lighting the first Nether portal and the start of the hardmode (stage 1, Blood Moons, new moon gloom). The world warns in chat at once and the HUD counts the days down. 0 = the hardmode begins the moment the portal is lit. Owner rule 2026-12-20: 3.")
                .defineInRange("hardmode-warning-days", 3, 0, 30);
        GIVE_STARTER_GUIDE = s.comment("Each player gets the starter guide book once, in the guide slot next to the inventory (not in a normal inventory slot).")
                .define("give-starter-guide", true);
        ENABLE_LOCAL_CHAT = s.comment("Chat is local by default, /global sends to everyone (BTW server.enable-local-chat).")
                .define("enable-local-chat", false);
        LOCAL_CHAT_RANGE = s.comment("Local chat range in blocks (BTW server.local-chat-range).")
                .defineInRange("local-chat-range", 128, 1, 30_000_000);
        BTW_MINING = s.comment("BTW mining: digging without a tool made for the block is very slow (about 7 times slower than vanilla on dirt), "
                + "and stone tools are weak. false = vanilla digging speeds.")
                .define("btw-mining", true);
        s.pop();
        s.push("nightmare");
        NIGHTMARE_ENABLED = s.comment("Nightmare Mode (after the add-on by elmi2305, MIT): world stages scale hostile mobs, night start, Blood Moon, mob cap. Off by default.")
                .define("enabled", false);
        NIGHTMARE_BLOODMARE = s.comment("Nightmare Mode challenge Bloodmare: every night after the Nether is a Blood Moon.")
                .define("bloodmare", false);
        NIGHTMARE_DEATH_EXPLOSION = s.comment("Nightmare Mode: a dying player is struck by lightning and the spot explodes (power 3, fire) one tick later, destroying the dropped items.")
                .define("death-explosion", true);
        NIGHTMARE_MORE_VARIANTS = s.comment("Nightmare Mode challenge More Variants (off in the add-on too): jungle, supercritical and lightning skeletons, Nitro and Gel creepers.")
                .define("more-variants", false);
        NIGHTMARE_EVOLVED_MOBS = s.comment("Nightmare Mode challenge Evolved Mobs: all mob variants can spawn, regardless of world progress.")
                .define("evolved-mobs", false);
        NIGHTMARE_UNKILLABLE_MOBS = s.comment("Nightmare Mode challenge Unkillable Mobs: monsters cannot take melee damage from players.")
                .define("unkillable-mobs", false);
        NIGHTMARE_MOB_REGEN = s.comment("Nightmare Mode: monsters heal 1 health every 120 minus 10 per stage ticks after 140 ticks without a hit. The add-on has this rule but its side check keeps it from ever running on the server; switch off to match the original.")
                .define("mob-regen", true);
        NIGHTMARE_ZOMBIE_VARIANTS = s.comment("Nightmare Mode: new zombies may carry a loadout (bone club, wooden sword, cave raider, piglin, tank, steel sword, diamond armour, pumpkin head) or be swapped for a crystalhead (from the Wither on) or a Shadow Zombie (from the Nether on). Switch off for plain zombies only.")
                .define("zombie-variants", true);
        NIGHTMARE_TOTAL_ECLIPSE = s.comment("Nightmare Mode challenge Total Eclipse: every day is an eclipse.")
                .define("total-eclipse", false);
        NIGHTMARE_PERFECT_START = s.comment("Nightmare Mode QoL Perfect Start: the world starts at day 2 and each new player gets a brick oven, a stone axe, a tangled web, 16 loose dirt slabs and 8 stone.")
                .define("perfect-start", false);
        NIGHTMARE_EXTRA_ARMOR = s.comment("Nightmare Mode QoL Extra Armor: each new player gets leather boots and a wool jacket, britches and tuque.")
                .define("extra-armor", false);
        NIGHTMARE_DARK_STORMY_NIGHT = s.comment("Nightmare Mode challenge Dark Stormy Night: rain may fall in the first 140000 ticks. Off: Nightmare Mode keeps the sky dry until then (not on worlds with cheats on).")
                .define("dark-stormy-night", false);
        NIGHTMARE_NO_HIT = s.comment("Nightmare Mode challenge NoHit: every player has half a heart, so any hit kills.")
                .define("no-hit", false);
        NIGHTMARE_FISHING_ALERTS = s.comment("Nightmare Mode: tell the player what special thing came up on the fishing line and how rare it is.")
                .define("fishing-alerts", true);
        NIGHTMARE_BUFFED_SQUIDS = s.comment("Nightmare Mode challenge Buffed Squids: squids swim as if everything around them were water, also on land.")
                .define("buffed-squids", false);
        NIGHTMARE_FAST_VILLAGERS = s.comment("Nightmare Mode quality of life Fast Villagers: villagers restock their trades four times a day (every 6000 ticks) instead of once. On by default in this pack, also with Nightmare Mode off.")
                .define("fast-villagers-on", true);
        NIGHTMARE_MAGIC_MONSTERS = s.comment("Nightmare Mode challenge Magic Monsters: only witches spawn naturally (more of them in the Nether and the End).")
                .define("magic-monsters", false);
        NIGHTMARE_NO_SKYBASES = s.comment("Nightmare Mode challenge No Skybases: logs, planks, slabs, stairs and wooden trapdoors fall like sand when nothing is below them.")
                .define("no-skybases", false);
        NIGHTMARE_REAL_TIME = s.comment("Nightmare Mode challenge Real Time: the day runs 36 times slower (a full day lasts 12 real hours). Hardmode starts after 47600 ticks of world time and the endgame after 96000.")
                .define("real-time", false);
        NIGHTMARE_NITE = s.comment("Nightmare Mode challenge NITE (Nightmare Is Too Easy, inspired by MITE): players start with 3 hearts and 3 shanks and gain them back by levelling up (1 heart and 1 shank for every 3 levels), raw food is safe, hunger costs and status penalties are lower, and mobs grow stronger the longer the world has existed.")
                .define("nite", false);
        NIGHTMARE_CANCER_MODE = s.comment("Nightmare Mode challenge Cancer Mode (the add-on's April Fools patch): crafted tools come out damaged, breaking blocks sometimes explodes, creepers teleport behind you and drop primed TNT, mobs reach 7 blocks, sleeping throws you into the sky, rainbow sky. Pure chaos, off by default.")
                .define("cancer-mode", false);
        NIGHTMARE_HORDE_MODE = s.comment("Nightmare Mode challenge Horde Mode: every hostile mob knows where the nearest player is and chases from anywhere, through walls (the add-on's tooltip: they were just going easy on you before).")
                .define("horde-mode", false);
        s.pop();
        s.push("mea");
        MEA_ENABLED = s.comment("Mobs Enhancement Addon rules (after M.E.A. by Pot_Tx, MIT): lower base health that rises with the Nether and Wither, tool reach, smarter creepers, skeletons, spiders, ghasts, silverfish and magma cubes. Off by default.")
                .define("enabled", false);
        MEA_DRIED_CRYSTALS = s.comment("M.E.A.'s End crystals (needs mea.enabled): a hit crystal explodes but stays, dried, and the attacker is struck by lightning. A dried crystal heals no dragon until a healthy one within 32 blocks has charged it for 32 seconds. Changes the dragon fight. On by default.")
                .define("dried-crystals", true);
        s.pop();
        s.push("mite");
        MITE_ENABLED = s.comment("The mobs after MITE (Avernite): Ghoul, Wight, Revenant, Shadow, Invisible Stalker, Hellhound, Wood and Phase Spider, vampire bats, Fire and Earth Elemental, Bone Lord and the four acid cubes. On by default, with or without Nightmare Mode. Off: none of them spawns naturally.")
                .define("enabled", true);
        MITE_WIGHT_DRAINS_LEVELS = s.comment("A Wight's touch takes one experience level, as in MITE, instead of weakening.")
                .define("wight-drains-levels", false);
        s.pop();
        s.push("endfight");
        ENDFIGHT_ELEMENTAL_ENABLED = s.comment("Elemental Trial (docs/END_FIGHT.md): before the Ender Dragon, the fire, ice and lightning dragons of Ice and Fire must be killed. Needs Ice and Fire; without it the vanilla dragon spawns as usual. Off by default.")
                .define("elemental-trial", false);
        ENDFIGHT_HEALTH_MULTIPLIER = s.comment("Elemental Trial: health multiplier of each elemental dragon (Ice and Fire stage 5 has 500).")
                .defineInRange("health-multiplier", 1.0, 0.1, 20.0);
        ENDFIGHT_TOUGHNESS_PER_PLAYER = s.comment("Elemental Trial: how many times tougher the three dragons get for each player after the first who joins the fight (2 = double each: 2 players 2x, 3 players 4x). It counts as health: the dragons take that many times less damage and crystals heal them that much slower. 1 = no change.")
                .defineInRange("toughness-per-player", 2.0, 1.0, 10.0);
        ENDFIGHT_KEEP_LOOT = s.comment("Elemental Trial: elemental dragons keep Ice and Fire's own loot (scales, blood, heart, skull). Off: they drop nothing but experience.")
                .define("keep-dragon-loot", false);
        ENDFIGHT_EXTRA_CRYSTALS = s.comment("End crystal towers added at random places (24 to 96 blocks from the centre, height 70 to 100, each an obsidian tower with a crystal on top) on top of the 10 vanilla pillars, once, when a player first reaches the End with the Elemental Trial or Nightmare rules on (Nightmare Mode has about 20 crystals in total). 0 = none.")
                .defineInRange("extra-crystals", 10, 0, 40);
        ENDFIGHT_EMPEROR_RULES = s.comment("Nightmare-style Ender Dragon (docs/NIGHTMARE_DATA.md): a fireball every 25 ticks with a rider (wither skeleton, charged creeper, dire wolf, TNT, witch), hits above 20 count a sixth of the excess, and breaking an End crystal by hand or arrow strikes you with lightning. On whenever Nightmare Mode is on; this switch turns it on without Nightmare Mode.")
                .define("emperor-rules", false);
        s.pop();
        SERVER_SPEC = s.build();
    }

    private BtcfConfig() {}

    public static boolean btwMining() { return read(BTW_MINING, () -> true); }

    /** Call once from the mod constructor: {@code BtcfConfig.register(ModLoadingContext.get())}. */
    public static void register(ModLoadingContext ctx) {
        ctx.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        ctx.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        ctx.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
    }

    /** Value of a config entry, or the default while the file is not loaded yet (SERVER specs load with the world). */
    private static <T> T read(ForgeConfigSpec.ConfigValue<T> v, Supplier<T> fallback) {
        try {
            return v.get();
        } catch (IllegalStateException notLoaded) {
            return fallback.get();
        }
    }

    public static boolean hardcoreBuoy() { return read(HARDCORE_BUOY, () -> true); }
    public static boolean disableEndText() { return read(DISABLE_END_TEXT, () -> true); }
    public static boolean disableGearBoxPowerDrain() { return read(DISABLE_GEAR_BOX_POWER_DRAIN, () -> false); }
    public static boolean increaseGhastSpawns() { return read(INCREASE_GHAST_SPAWNS, () -> false); }
    public static boolean increaseLargeBiomeHcs() { return read(INCREASE_LARGE_BIOME_HCS, () -> true); }
    public static boolean enableSnowRework() { return read(ENABLE_SNOW_REWORK, () -> false); }
    public static boolean useHardcoreHeartsInSurvival() { return read(USE_HARDCORE_HEARTS_IN_SURVIVAL, () -> true); }
    public static int nauseaStrength() { return read(NAUSEA_STRENGTH, () -> 3); }
    public static boolean showStatusWords() { return read(SHOW_STATUS_WORDS, () -> true); }
    public static boolean bloodmoonColors() { return read(BLOODMOON_COLORS, () -> true); }

    public static boolean bloodMoonHelper() { return read(BLOOD_MOON_HELPER, () -> true); }

    public static boolean showDateTimer() { return read(SHOW_DATE_TIMER, () -> true); }
    public static float motUpSpeed() { return read(MOT_UP_SPEED, () -> 10.0).floatValue(); }
    public static float motDownSpeed() { return read(MOT_DOWN_SPEED, () -> 0.25).floatValue(); }
    public static boolean motPlayerAffected() { return read(MOT_PLAYER_AFFECTED, () -> true); }
    public static void setMotUpSpeed(double v) { MOT_UP_SPEED.set(v); MOT_UP_SPEED.save(); }
    public static void setMotDownSpeed(double v) { MOT_DOWN_SPEED.set(v); MOT_DOWN_SPEED.save(); }
    public static void setMotPlayerAffected(boolean v) { MOT_PLAYER_AFFECTED.set(v); MOT_PLAYER_AFFECTED.save(); }
    public static boolean fullBright() { return read(FULL_BRIGHT, () -> false); }
    public static boolean classicTitleScreen() { return read(CLASSIC_TITLE_SCREEN, () -> true); }
    public static boolean advancementsBtwTabsOnly() { return read(ADVANCEMENTS_BTW_TABS_ONLY, () -> true); }
    public static boolean showRealTimer() { return read(SHOW_REAL_TIMER, () -> false); }
    public static boolean showConfigOnHud() { return read(SHOW_CONFIG_ON_HUD, () -> true); }
    public static boolean potionParticles() { return read(POTION_PARTICLES, () -> true); }
    public static int enableHardcorePlayerNames() { return read(ENABLE_HARDCORE_PLAYER_NAMES, () -> 2); }
    public static boolean initialSpawnIsHardcore() { return read(INITIAL_SPAWN_IS_HARDCORE, () -> false); }
    public static int hardmodeWarningDays() { return read(HARDMODE_WARNING_DAYS, () -> 3); }
    public static boolean giveStarterGuide() { return read(GIVE_STARTER_GUIDE, () -> true); }
    public static boolean alwaysSpawnTogether() { return read(ALWAYS_SPAWN_TOGETHER, () -> false); }
    public static int maxPlayersPerHardcoreSpawnLocation() { return read(MAX_PLAYERS_PER_HARDCORE_SPAWN_LOCATION, () -> 4); }
    public static boolean nightmareEnabled() { return read(NIGHTMARE_ENABLED, () -> false); }
    public static boolean nightmareDeathExplosion() { return read(NIGHTMARE_DEATH_EXPLOSION, () -> true); }
    public static boolean nightmareMoreVariants() { return read(NIGHTMARE_MORE_VARIANTS, () -> false); }
    public static boolean nightmareEvolvedMobs() { return read(NIGHTMARE_EVOLVED_MOBS, () -> false); }
    public static boolean nightmareUnkillableMobs() { return read(NIGHTMARE_UNKILLABLE_MOBS, () -> false); }
    public static boolean nightmareMobRegen() { return read(NIGHTMARE_MOB_REGEN, () -> true); }
    public static boolean nightmareZombieVariants() { return read(NIGHTMARE_ZOMBIE_VARIANTS, () -> true); }
    public static boolean nightmareTotalEclipse() { return read(NIGHTMARE_TOTAL_ECLIPSE, () -> false); }
    public static boolean nightmarePerfectStart() { return read(NIGHTMARE_PERFECT_START, () -> false); }
    public static boolean nightmareDarkStormyNight() { return read(NIGHTMARE_DARK_STORMY_NIGHT, () -> false); }
    public static boolean fearVignette() { return read(FEAR_VIGNETTE, () -> true); }
    public static boolean meaEnabled() { return read(MEA_ENABLED, () -> false); }
    public static boolean miteEnabled() { return miteOverride != null ? miteOverride : read(MITE_ENABLED, () -> true); }

    private static volatile Boolean miteOverride;

    /**
     * For GameTests: the switch without writing the config file, null to follow the file again. Setting the value and
     * putting it back in one tick races the file's autosave and reload, and could leave it off for the rest of the run.
     */
    public static void forceMiteEnabled(Boolean enabled) {
        miteOverride = enabled;
    }
    public static boolean miteWightDrainsLevels() { return read(MITE_WIGHT_DRAINS_LEVELS, () -> false); }
    public static boolean meaDriedCrystals() { return read(MEA_DRIED_CRYSTALS, () -> true); }
    public static boolean nightmareFastVillagers() { return read(NIGHTMARE_FAST_VILLAGERS, () -> true); }
    public static boolean nightmareBuffedSquids() { return read(NIGHTMARE_BUFFED_SQUIDS, () -> false); }
    public static boolean nightmareMagicMonsters() { return read(NIGHTMARE_MAGIC_MONSTERS, () -> false); }
    public static boolean nightmareNoSkybases() { return read(NIGHTMARE_NO_SKYBASES, () -> false); }
    public static boolean nightmareNite() { return read(NIGHTMARE_NITE, () -> false); }
    public static boolean nightmareCancerMode() { return read(NIGHTMARE_CANCER_MODE, () -> false); }
    public static boolean nightmareHordeMode() { return read(NIGHTMARE_HORDE_MODE, () -> false); }
    public static boolean cancerWarpedRendering() { return read(CANCER_WARPED_RENDERING, () -> true); }
    public static boolean cancerMenu() { return read(CANCER_MENU, () -> false); }
    /** Client only: keeps the title screen's look in step with the world last joined. Writes the file only on a change. */
    public static void rememberCancerMenu(boolean on) {
        if (cancerMenu() != on) {
            CANCER_MENU.set(on);
            CANCER_MENU.save();
        }
    }
    public static boolean nightmareRealTime() { return read(NIGHTMARE_REAL_TIME, () -> false); }
    public static boolean nightmareNoHit() { return read(NIGHTMARE_NO_HIT, () -> false); }
    public static boolean nightmareFishingAlerts() { return read(NIGHTMARE_FISHING_ALERTS, () -> true); }
    public static boolean nightmareExtraArmor() { return read(NIGHTMARE_EXTRA_ARMOR, () -> false); }
    public static boolean nightmareBloodmare() { return bloodmareOverride != null ? bloodmareOverride : read(NIGHTMARE_BLOODMARE, () -> false); }

    private static volatile Boolean bloodmareOverride;

    /** Tests: switches Bloodmare in memory, never through the config file, which may be reloading. Null follows the config. */
    public static void forceBloodmare(Boolean on) {
        bloodmareOverride = on;
    }
    public static boolean endfightElementalTrial() { return read(ENDFIGHT_ELEMENTAL_ENABLED, () -> false); }
    public static double endfightHealthMultiplier() { return read(ENDFIGHT_HEALTH_MULTIPLIER, () -> 1.0); }
    public static double endfightToughnessPerPlayer() { return read(ENDFIGHT_TOUGHNESS_PER_PLAYER, () -> 2.0); }
    public static boolean endfightKeepDragonLoot() { return read(ENDFIGHT_KEEP_LOOT, () -> false); }
    public static boolean endfightEmperorRules() { return read(ENDFIGHT_EMPEROR_RULES, () -> false); }
    public static int endfightExtraCrystals() { return read(ENDFIGHT_EXTRA_CRYSTALS, () -> 10); }
    public static boolean enableLocalChat() { return read(ENABLE_LOCAL_CHAT, () -> false); }
    public static int localChatRange() { return read(LOCAL_CHAT_RANGE, () -> 128); }
}
