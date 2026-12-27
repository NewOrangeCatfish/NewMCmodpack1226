package io.github.neworangecatfish.oat.bench;

import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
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
            case "factory" -> new FactoryBase();
            case "farmobs" -> new FarMobs();
            case "mekanism" -> new MekanismBase(false);
            case "mekanismidle" -> new MekanismBase(true);
            case "tinkers" -> new TinkersBase(false);
            case "tinkersidle" -> new TinkersBase(true);
            case "flat" -> new Flat();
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
        plain(server, player);
    }

    /** The set-up every scene shares. */
    final void plain(MinecraftServer server, ServerPlayer player) {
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

    /** The bare flat world: what the machine scenes cost without their machines. */
    static final class Flat extends Scenario {
        @Override
        String name() {
            return "flat";
        }

        @Override
        boolean flat() {
            return true;
        }

        @Override
        boolean spawning() {
            return false;
        }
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
    static class Mobs extends Scenario {
        private static final String[] KINDS = {"zombie", "zombie", "skeleton", "spider", "cow", "pig", "sheep", "zombie"};
        static final int COUNT = 240;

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
            walls(level, 0, 0, 24);
            // A ring of rows around the player, two blocks apart, the same places every run.
            fill(server, level, 0, 0, 20, 6, COUNT, 0);
        }

        static void walls(ServerLevel level, int cx, int cz, int r) {
            level.getChunk(cx >> 4, cz >> 4);
            int y = surface(level, cx, cz);
            for (int i = -r; i <= r; i++) {
                for (int up = 0; up < 3; up++) {
                    for (var at : new BlockPos[] {new BlockPos(cx + i, y + up, cz - r), new BlockPos(cx + i, y + up, cz + r),
                            new BlockPos(cx - r, y + up, cz + i), new BlockPos(cx + r, y + up, cz + i)}) {
                        level.setBlock(at, Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    }
                }
            }
        }

        /** Summons up to {@code count} mobs in rows two blocks apart, leaving the middle {@code hole} blocks free. */
        static void fill(MinecraftServer server, ServerLevel level, int cx, int cz, int r, int hole, int count, int first) {
            int y = surface(level, cx, cz);
            int placed = 0;
            for (int x = -r; x <= r && placed < count; x += 2) {
                for (int z = -r; z <= r && placed < count; z += 2) {
                    if (Math.abs(x) < hole && Math.abs(z) < hole) {
                        continue;
                    }
                    command(server, "summon minecraft:" + KINDS[(first + placed) % KINDS.length] + " " + (cx + x) + " " + y + " "
                            + (cz + z) + " {PersistenceRequired:1b,Invulnerable:1b}");
                    placed++;
                }
            }
        }
    }

    /** The same 240 mobs in four pens 72 blocks from the player: the ones the far-mob slower thinking is about. */
    static final class FarMobs extends Mobs {
        private static final int[][] PENS = {{72, 0}, {-72, 0}, {0, 72}, {0, -72}};

        @Override
        String name() {
            return "farmobs";
        }

        @Override
        void setUp(MinecraftServer server, ServerPlayer player) {
            plain(server, player);
            ServerLevel level = server.overworld();
            for (int i = 0; i < PENS.length; i++) {
                walls(level, PENS[i][0], PENS[i][1], 10);
                fill(server, level, PENS[i][0], PENS[i][1], 7, 0, COUNT / PENS.length, i * COUNT / PENS.length);
            }
        }
    }
}
