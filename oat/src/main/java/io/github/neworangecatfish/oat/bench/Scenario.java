package io.github.neworangecatfish.oat.bench;

import java.util.List;
import java.util.Locale;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The scenes that get measured. Same world seed, same places and same time of day in every run. */
abstract class Scenario {
    /** Midnight of day 10: past the Nightmare grace period, and it stays there. */
    private static final long NIGHT = 10 * 24000L + 18000L;

    private Vec3 anchor;

    static Scenario of(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "normal" -> new Normal();
            case "travel" -> new Travel();
            case "mobs" -> new Mobs();
            case "create" -> new CreateBase();
            default -> throw new IllegalArgumentException("unknown oat.bench scenario: " + name);
        };
    }

    abstract String name();

    boolean flat() {
        return false;
    }

    /** False for the scenes that bring their own load: nothing may spawn into them. */
    boolean spawning() {
        return true;
    }

    /** Most mobs a scene without spawning may hold at the end. */
    int ownMobs() {
        return 0;
    }

    void setUp(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = server.overworld();
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        // No explosion or hungry mob may change the scene: it would no longer be the same load from run to run.
        rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, server);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, server);
        rules.getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true, server);
        level.setDayTime(NIGHT);
        level.setWeatherParameters(1_000_000, 0, false, false);
        player.setGameMode(GameType.SURVIVAL);
        // Full damage resistance: mobs still hunt the player, which is the load to measure, but nobody dies.
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 4, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SATURATION, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        anchor = new Vec3(0.5, surface(level, 0, 0), 0.5);
        move(server, player, anchor);
    }

    /** Called every tick after {@link #setUp}. Puts the player back when knocked or washed away. */
    void tick(MinecraftServer server, ServerPlayer player, int tick) {
        // Every tick, not once: a new Nightmare world has a spawn-free grace period, and when the night above ends it, btcf
        // switches mob spawning back on. This runs after that, in the same tick, so nothing gets to spawn.
        GameRules.BooleanValue spawn = server.overworld().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        if (!spawning() && spawn.get()) {
            spawn.set(false, server);
        }
        if (tick % 40 == 0 && player.position().distanceToSqr(anchor) > 4) {
            move(server, player, anchor);
        }
    }

    /** Extra report lines that show the scene really ran. */
    List<String> check(MinecraftServer server) {
        return List.of();
    }

    static void move(MinecraftServer server, ServerPlayer player, Vec3 to) {
        player.teleportTo(server.overworld(), to.x, to.y, to.z, 0, 0);
    }

    /** The first free block above the ground. */
    static int surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    /** One player standing in a normal world at night, mobs spawning as usual. */
    static final class Normal extends Scenario {
        @Override
        String name() {
            return "normal";
        }
    }

    /** The player flies east at 16 blocks a second, so chunks are made and loaded all the time. */
    static final class Travel extends Scenario {
        @Override
        String name() {
            return "travel";
        }

        @Override
        void setUp(MinecraftServer server, ServerPlayer player) {
            super.setUp(server, player);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }

        @Override
        void tick(MinecraftServer server, ServerPlayer player, int tick) {
            if (tick % 10 == 0) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                move(server, player, new Vec3(0.5 + tick / 10 * 8, 160, 0.5));
            }
        }
    }

    /** A walled field of 240 mobs around the player, on flat ground, nothing new spawning. */
    static final class Mobs extends Scenario {
        private static final String[] KINDS = {"zombie", "zombie", "skeleton", "spider", "cow", "pig", "sheep", "zombie"};
        private static final int COUNT = 240;

        @Override
        String name() {
            return "mobs";
        }

        @Override
        boolean flat() {
            return true;
        }

        @Override
        boolean spawning() {
            return false;
        }

        @Override
        int ownMobs() {
            return COUNT;
        }

        @Override
        void setUp(MinecraftServer server, ServerPlayer player) {
            super.setUp(server, player);
            ServerLevel level = server.overworld();
            int y = surface(level, 0, 0);
            for (int i = -24; i <= 24; i++) {
                for (int up = 0; up < 3; up++) {
                    for (var at : new net.minecraft.core.BlockPos[] {new net.minecraft.core.BlockPos(i, y + up, -24),
                            new net.minecraft.core.BlockPos(i, y + up, 24), new net.minecraft.core.BlockPos(-24, y + up, i),
                            new net.minecraft.core.BlockPos(24, y + up, i)}) {
                        level.setBlock(at, Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    }
                }
            }
            // A ring of rows around the player, two blocks apart, the same places every run.
            int placed = 0;
            for (int x = -20; x <= 20 && placed < COUNT; x += 2) {
                for (int z = -20; z <= 20 && placed < COUNT; z += 2) {
                    if (Math.abs(x) < 6 && Math.abs(z) < 6) {
                        continue;
                    }
                    command(server, "summon minecraft:" + KINDS[placed % KINDS.length] + " " + x + " " + y + " " + z
                            + " {PersistenceRequired:1b,Invulnerable:1b}");
                    placed++;
                }
            }
        }
    }
}
