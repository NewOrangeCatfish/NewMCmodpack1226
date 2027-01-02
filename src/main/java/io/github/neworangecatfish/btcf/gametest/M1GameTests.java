package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.netty.channel.embedded.EmbeddedChannel;
import io.github.neworangecatfish.btcf.command.BtcfCommands;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.player.BtcfFoodData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.player.PlayerRules;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * M1 core rules, headless. All tests run in their own batches, apart from the default batch: the power
 * tests there depend on timing and failed when 25 extra tests ran in the same batch.
 * One survival test player per test; every test sets the difficulty mode it needs. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class M1GameTests {

    // ---- helpers ----

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-test"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        // Forge reads this attribute when sending; "NONE" marks a vanilla client, so mod packets are skipped.
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    /** Runs the player's own tick n times, then the body (ServerPlayer.doTick is normally called by the network handler). */
    private static void after(GameTestHelper h, ServerPlayer p, int n, Runnable body) {
        h.runAfterDelay(1, () -> {
            for (int i = 0; i < n; i++) {
                p.doTick();
            }
            body.run();
        });
    }

    private static void finish(GameTestHelper h, ServerPlayer... players) {
        for (ServerPlayer p : players) {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    private static void setMode(GameTestHelper h, String id) {
        DifficultyData.get(h.getLevel().getServer()).set(DifficultyModes.get().byId(id));
    }

    private static CommandSourceStack source(GameTestHelper h) {
        return h.getLevel().getServer().createCommandSourceStack().withPermission(4);
    }

    // ---- food data ----

    @GameTest(template = "empty", batch = "m1")
    public static void foodDataIsReplaced(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        h.assertTrue(p.getFoodData() instanceof BtcfFoodData, "food data is BtcfFoodData");
        BtcfPlayerData d = BtcfPlayerData.get(p);
        h.assertTrue(d != null && d.hunger.food() == 60, "new player has food 60");
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "vanilla view is 20");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "m1")
    public static void eatingUsesThreePointsPerShank(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(30);
        d.hunger.setSaturation(0f);
        p.getFoodData().eat(5, 0.6f); // a food with no BTW entry: 5 shanks = 15 points, no saturation while it all fits
        h.assertTrue(d.hunger.food() == 45, "food 45, got " + d.hunger.food());
        h.assertTrue(d.hunger.saturation() == 0f, "no saturation, got " + d.hunger.saturation());
        h.assertTrue(p.getFoodData().getFoodLevel() == 15, "vanilla level 15");
        p.getFoodData().eat(10, 0.6f); // 30 points: 15 fit, 15 excess -> 15 * 0.6 / 3 = 3
        h.assertTrue(d.hunger.food() == 60, "food 60, got " + d.hunger.food());
        h.assertTrue(Math.abs(d.hunger.saturation() - 3f) < 1e-4, "saturation 3, got " + d.hunger.saturation());
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "m1")
    public static void exhaustionCostsFoodPoint(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(30);
        d.hunger.setSaturation(0f);
        p.getFoodData().addExhaustion(1.4f);
        after(h, p, 3, () -> {
            h.assertTrue(d.hunger.food() == 29, "food 29, got " + d.hunger.food());
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void regenHealsOnceAfter400Ticks(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(60, 0f, 0f, 399, 0);
        p.setHealth(10f);
        after(h, p, 3, () -> {
            h.assertTrue(p.getHealth() >= 11f && p.getHealth() < 12f, "healed one half heart, health " + p.getHealth());
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void noRegenAtTwentyFourFood(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(24, 0f, 0f, 399, 0);
        p.setHealth(10f);
        after(h, p, 5, () -> {
            h.assertTrue(p.getHealth() == 10f, "no regen at food 24, health " + p.getHealth());
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "m1", timeoutTicks = 200)
    public static void starvationHurtsAndStarvingLadderApplies(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(0, 0f, 0f, 79, 0);
        p.setHealth(20f);
        h.succeedWhen(() -> {
            p.doTick();
            h.assertTrue(p.getHealth() < 20f, "starvation damage taken, health " + p.getHealth());
            h.assertTrue(d.levels[StatusCategory.HUNGER.ordinal()] == 5, "hunger level 5 (starving)");
            h.assertTrue(p.hasEffect(MobEffects.CONFUSION), "starving adds nausea");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    // ---- status ladders applied to a player ----

    @GameTest(template = "empty", batch = "m1")
    public static void famishedBlocksJumpAndSprintAndSlowsPlayer(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(10, 0f, 0f, 0, 0);   // standard: famished (6 < food <= 12)
        p.setSprinting(true);
        after(h, p, 3, () -> {
            h.assertTrue(d.levels[StatusCategory.HUNGER.ordinal()] == 3, "famished, got " + d.levels[1]);
            h.assertTrue(!p.isSprinting(), "sprint blocked");
            var mod = p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(UUID.fromString("5b2f4c7e-1a0d-4e0a-9a54-6a2d9d3c1b01"));
            h.assertTrue(mod != null && Math.abs(mod.getAmount() + 0.5) < 1e-6, "movement x0.5");
            var atk = p.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(UUID.fromString("5b2f4c7e-1a0d-4e0a-9a54-6a2d9d3c1b02"));
            h.assertTrue(atk != null && Math.abs(atk.getAmount() + 0.5) < 1e-6, "attack x0.5");
            p.setOnGround(true);
            p.jumpFromGround();
            h.assertTrue(p.getDeltaMovement().y == 0.0, "jump blocked, dy " + p.getDeltaMovement().y);
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void healthLadderFollowsHealth(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(60, 0f, 0f, 0, 0);
        p.setHealth(5f);   // standard: wounded (4 < health <= 6)
        after(h, p, 3, () -> {
            h.assertTrue(d.levels[StatusCategory.HEALTH.ordinal()] == 3, "wounded, got " + d.levels[2]);
            p.setHealth(1f);
            after(h, p, 3, () -> {
                h.assertTrue(d.levels[StatusCategory.HEALTH.ordinal()] == 5, "dying, got " + d.levels[2]);
                finish(h, p);
            });
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void fatLadderFollowsSaturation(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(60, 15f, 0f, 0, 0);
        after(h, p, 3, () -> {
            h.assertTrue(d.levels[StatusCategory.FAT.ordinal()] == 2, "chubby, got " + d.levels[3]);
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "modes_relaxed")
    public static void relaxedModeWidensTheBands(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(10, 0f, 0f, 0, 0);
        setMode(h, "btw:relaxed");   // gap 2: food 10 is only hungry (level 2), not famished
        after(h, p, 3, () -> {
            h.assertTrue(d.levels[StatusCategory.HUNGER.ordinal()] == 2, "relaxed: hungry, got " + d.levels[1]);
            setMode(h, "btw:standard");
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void creativeHasNoLadders(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        p.setGameMode(GameType.CREATIVE);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.restore(0, 0f, 0f, 0, 0);
        after(h, p, 3, () -> {
            h.assertTrue(d.levels[StatusCategory.HUNGER.ordinal()] == 0, "creative: no hunger level");
            finish(h, p);
        });
    }

    // ---- gloom ----

    @GameTest(template = "empty", batch = "m1")
    public static void gloomDamageBypassesArmor(GameTestHelper h) {
        var src = PlayerRules.gloomSource(h.getLevel());
        h.assertTrue(src.is(DamageTypeTags.BYPASSES_ARMOR), "gloom bypasses armor");
        h.assertTrue("btcf_gloom".equals(src.type().msgId()), "message id");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "m1", timeoutTicks = 300)
    public static void darknessRaisesGloomAndLightResetsIt(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        // close the 9 faces around the two cells the player occupies, all inside the 3x3x3 test area
        // (a bigger box would overwrite the neighbouring tests)
        BlockPos[] walls = {new BlockPos(0, 1, 1), new BlockPos(2, 1, 1), new BlockPos(1, 1, 0), new BlockPos(1, 1, 2),
                new BlockPos(1, 0, 1), new BlockPos(0, 2, 1), new BlockPos(2, 2, 1), new BlockPos(1, 2, 0),
                new BlockPos(1, 2, 2), new BlockPos(1, 3, 1)};
        for (BlockPos w : walls) {
            h.setBlock(w, Blocks.STONE);
        }
        h.succeedWhen(() -> {
            p.doTick();
            h.assertTrue(d.gloom.level() >= 1, "gloom level at least 1, got " + d.gloom.level());
            h.assertTrue(d.levels[StatusCategory.GLOOM.ordinal()] >= 1, "gloom ladder level synced");
            var mod = p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(UUID.fromString("5b2f4c7e-1a0d-4e0a-9a54-6a2d9d3c1b01"));
            h.assertTrue(mod != null && mod.getAmount() < 0, "gloom slows movement");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty", batch = "m1")
    public static void gloomResetsInLight(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.gloom.restore(2, 500);
        // put a light source next to the player so the test cell is lit
        h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        h.setBlock(new BlockPos(1, 0, 1), Blocks.GLOWSTONE);
        after(h, p, 5, () -> {
            h.assertTrue(d.gloom.level() == 0, "gloom reset in light, got " + d.gloom.level());
            finish(h, p);
        });
    }

    // ---- difficulty and commands ----

    @GameTest(template = "empty", batch = "modes_cmd")
    public static void difficultyCommandShowsAndSetsMode(GameTestHelper h) throws CommandSyntaxException {
        MinecraftServer s = h.getLevel().getServer();
        DifficultyData.get(s).set(DifficultyModes.get().byId("btw:standard"));
        var disp = s.getCommands().getDispatcher();
        h.assertTrue(disp.execute("difficulty", source(h)) == 1, "show works");
        h.assertTrue(disp.execute("difficulty relaxed", source(h)) == 1, "set relaxed works");
        h.assertTrue(DifficultyData.current(s).id().equals("btw:relaxed"), "mode is relaxed");
        h.assertTrue(disp.execute("difficulty btw:hostile", source(h)) == 1, "set hostile works");
        h.assertTrue(DifficultyData.current(s).id().equals("btw:hostile"), "mode is hostile");
        h.assertTrue(disp.execute("difficulty nonsense", source(h)) == 0, "unknown mode refused");
        DifficultyData.get(s).set(DifficultyModes.get().byId("btw:standard"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "modes_locked")
    public static void lockedHostileRefusesChanges(GameTestHelper h) throws CommandSyntaxException {
        MinecraftServer s = h.getLevel().getServer();
        DifficultyData.get(s).set(DifficultyModes.get().byId("btw:hostile_locked"));
        var disp = s.getCommands().getDispatcher();
        h.assertTrue(disp.execute("difficulty relaxed", source(h)) == 0, "locked: change refused");
        h.assertTrue(DifficultyData.current(s).id().equals("btw:hostile_locked"), "still locked hostile");
        DifficultyData.get(s).set(DifficultyModes.get().byId("btw:standard"));
        h.assertTrue(disp.execute("difficulty btw:hostile_locked", source(h)) == 0, "cannot switch into the locked mode");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "modes_vanilla")
    public static void vanillaDifficultyNamesStillWork(GameTestHelper h) throws CommandSyntaxException {
        MinecraftServer s = h.getLevel().getServer();
        var disp = s.getCommands().getDispatcher();
        h.assertTrue(disp.execute("difficulty hard", source(h)) == 1, "vanilla name accepted");
        h.assertTrue(s.getWorldData().getDifficulty() == Difficulty.HARD, "vanilla difficulty is hard");
        s.setDifficulty(Difficulty.NORMAL, true);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "m1")
    public static void locCommandWorksAndGlobalIsGatedByConfig(GameTestHelper h) throws CommandSyntaxException {
        MinecraftServer s = h.getLevel().getServer();
        var disp = s.getCommands().getDispatcher();
        h.assertTrue(disp.execute("loc", source(h)) == 1, "/loc runs");
        h.assertTrue(!BtcfConfig.enableLocalChat(), "local chat is off by default");
        boolean refused = false;
        try {
            disp.execute("g hello", source(h));
        } catch (CommandSyntaxException e) {
            refused = true;
        }
        h.assertTrue(refused, "/g not available while local chat is off");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "m1")
    public static void localChatReachesOnlyNearbyPlayers(GameTestHelper h) {
        ServerPlayer a = survivalPlayer(h);
        ServerPlayer b = survivalPlayer(h);
        ServerPlayer far = survivalPlayer(h);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        far.teleportTo(h.getLevel(), at.x + 300, at.y, at.z, 0f, 0f);
        List<ServerPlayer> heard = BtcfCommands.localRecipients(a, List.of(a, b, far), 128);
        h.assertTrue(heard.contains(a) && heard.contains(b) && !heard.contains(far), "range filter, got " + heard.size());
        finish(h, a, b, far);
    }

    // ---- persistence ----

    @GameTest(template = "empty", batch = "m1")
    public static void playerDataRoundTrips(GameTestHelper h) {
        BtcfPlayerData a = new BtcfPlayerData();
        a.hungerInitialized = true;
        a.hunger.restore(41, 7.5f, 2.25f, 123, 77);
        a.gloom.restore(2, 345);
        a.lastAssignTime = 99999L;
        a.hasSpawn = true;
        a.spawnDimension = "minecraft:overworld";
        a.spawnX = 1234.5;
        a.spawnY = 70;
        a.spawnZ = -987.5;
        CompoundTag t = a.serializeNBT();
        BtcfPlayerData b = new BtcfPlayerData();
        b.deserializeNBT(t);
        h.assertTrue(b.hungerInitialized && b.hunger.food() == 41 && b.hunger.saturation() == 7.5f
                && b.hunger.exhaustion() == 2.25f && b.hunger.regenTimer() == 123 && b.hunger.timeTimer() == 77, "hunger");
        h.assertTrue(b.gloom.level() == 2 && b.gloom.counter() == 345, "gloom");
        h.assertTrue(b.lastAssignTime == 99999L && b.hasSpawn && b.spawnX == 1234.5 && b.spawnZ == -987.5, "spawn");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "m1")
    public static void vanillaSaveTagsStayReadable(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(31);
        CompoundTag t = new CompoundTag();
        p.getFoodData().addAdditionalSaveData(t);
        h.assertTrue(t.getInt("foodLevel") == 11, "vanilla foodLevel 11, got " + t.getInt("foodLevel"));
        finish(h, p);
    }

    /** The height map looks straight through powder snow, so a spawn there froze the player (seen in the client). */
    @GameTest(template = "arena", batch = "btcf_powder_spawn")
    public static void noSpawnInsidePowderSnow(GameTestHelper h) {
        net.minecraft.core.BlockPos floor = new net.minecraft.core.BlockPos(3, 1, 3);
        h.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(floor.above(), net.minecraft.world.level.block.Blocks.POWDER_SNOW);
        net.minecraft.core.BlockPos in = h.absolutePos(floor.above());
        h.assertTrue(HardcoreSpawn.surface(h.getLevel(), in.getX(), in.getZ(), Integer.MIN_VALUE) == null, "no spawn in powder snow");
        net.minecraft.core.BlockPos dry = HardcoreSpawn.outOfPowderSnow(h.getLevel(), in);
        h.assertTrue(dry != null && !h.getLevel().getBlockState(dry).is(net.minecraft.world.level.block.Blocks.POWDER_SNOW),
                "a new player in powder snow is moved to a dry spot, got " + dry);
        h.setBlock(floor.above(), net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(in.equals(HardcoreSpawn.surface(h.getLevel(), in.getX(), in.getZ(), Integer.MIN_VALUE)), "without snow the spot is fine");
        h.assertTrue(HardcoreSpawn.outOfPowderSnow(h.getLevel(), in) == null, "nobody is moved out of thin air");
        h.succeed();
    }

    // ---- hardcore spawn ----

    @GameTest(template = "empty", batch = "m1", timeoutTicks = 600)
    public static void hardcoreSpawnPlacesPlayerInTheRingThenSoftRespawns(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        BlockPos center = h.getLevel().getSharedSpawnPos();
        d.lastAssignTime = 0;
        d.hasSpawn = false;
        HardcoreSpawn.Outcome o = HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(42));
        h.assertTrue(o == HardcoreSpawn.Outcome.NEW, "new assignment, got " + o);
        double dist = Math.hypot(p.getX() - center.getX(), p.getZ() - center.getZ());
        h.assertTrue(dist >= 995 && dist <= 2005, "distance from world spawn 1000..2000, got " + dist);
        h.assertTrue(d.hasSpawn && d.lastAssignTime == h.getLevel().getServer().overworld().getGameTime(), "bookkeeping");
        // soft respawn: same place, 10 health, food penalty
        double x = p.getX(), z = p.getZ();
        p.teleportTo(h.getLevel(), center.getX(), 80, center.getZ(), 0f, 0f);
        d.foodAtDeath = 60;
        p.setHealth(20f);
        HardcoreSpawn.softRespawnEnabled = true;
        HardcoreSpawn.Outcome o2;
        try {
            o2 = HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(1));
        } finally {
            HardcoreSpawn.softRespawnEnabled = false;
        }
        h.assertTrue(o2 == HardcoreSpawn.Outcome.SOFT, "soft respawn, got " + o2);
        h.assertTrue(Math.abs(p.getX() - x) < 1e-6 && Math.abs(p.getZ() - z) < 1e-6, "back at the same place");
        h.assertTrue(p.getHealth() == 10f, "health 10");
        h.assertTrue(d.hunger.food() == 54, "food 54, got " + d.hunger.food());
        finish(h, p);
    }

    /** Making chunks far away froze the server at the respawn; they are now made while the death screen is up. */
    @GameTest(template = "empty", batch = "btcf_spawn_ahead", timeoutTicks = 1200)
    public static void deathMakesTheNextSpawnChunksAhead(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.lastAssignTime = 0;
        d.hasSpawn = false;
        p.kill();
        java.util.List<BlockPos> columns = HardcoreSpawn.plannedColumns(p.getUUID());
        h.assertTrue(!columns.isEmpty(), "death draws the columns of the next spawn");
        h.succeedWhen(() -> {
            BlockPos first = columns.get(0);   // the others are spares, see theSparePlacesAreNotMadeAlongside
            h.assertTrue(h.getLevel().getChunkSource().getChunkNow(first.getX() >> 4, first.getZ() >> 4) != null, "chunk made at " + first);
            // any surface will do: the test world is flat and lies far under the sea level a real world is held to
            HardcoreSpawn.Outcome o = HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(8));
            h.assertTrue(o == HardcoreSpawn.Outcome.NEW, "a new place, got " + o);
            h.assertTrue(first.getX() == p.getBlockX() && first.getZ() == p.getBlockZ(),
                    "spawned on the prepared column, got " + p.blockPosition() + " of " + columns);
            h.assertTrue(HardcoreSpawn.plannedColumns(p.getUUID()).isEmpty(), "the columns are used up");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Owner playtest 1: two deaths in a row put the player at the exact same spot. Now every respawn is somewhere new. */
    @GameTest(template = "empty", batch = "m1", timeoutTicks = 600)
    public static void everyRespawnPicksANewPlace(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.lastAssignTime = 0;
        d.hasSpawn = false;
        HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(42));
        double x = p.getX(), z = p.getZ();
        for (int i = 0; i < 3; i++) {
            // died again a minute later: the old rule would have put the player back at (x, z)
            HardcoreSpawn.Outcome o = HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(42)); // same seed on purpose
            h.assertTrue(o == HardcoreSpawn.Outcome.NEW, "a new place each time, got " + o);
            double moved = Math.hypot(p.getX() - x, p.getZ() - z);
            h.assertTrue(moved >= HardcoreSpawn.MIN_DISTANCE_FROM_PREVIOUS, "at least 128 blocks from the previous spawn, got " + moved);
            x = p.getX();
            z = p.getZ();
        }
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "modes_classic")
    public static void classicModeSkipsHardcoreSpawn(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        setMode(h, "btw:classic");
        HardcoreSpawn.Outcome o = HardcoreSpawn.assign(p, Integer.MIN_VALUE, new Random(1));
        setMode(h, "btw:standard");
        h.assertTrue(o == HardcoreSpawn.Outcome.NOT_APPLICABLE, "classic: no hardcore spawn, got " + o);
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "m1", timeoutTicks = 600)
    public static void secondPlayerSpawnsNearTheFirst(GameTestHelper h) {
        ServerPlayer a = survivalPlayer(h);
        ServerPlayer b = survivalPlayer(h);
        HardcoreSpawn.assign(a, Integer.MIN_VALUE, new Random(5));
        var first = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(a);
        first.lastAssignTime -= 1; // as if the first player was cast out a moment ago
        HardcoreSpawn.Outcome o = HardcoreSpawn.assign(b, Integer.MIN_VALUE, new Random(6));
        h.assertTrue(o == HardcoreSpawn.Outcome.TOGETHER, "together, got " + o);
        h.assertTrue(io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(b).lastAssignTime == first.lastAssignTime,
                "the second player keeps the first one's cast time, as in BTW");
        double dist = Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
        h.assertTrue(dist <= 101, "within 100 blocks, got " + dist);
        finish(h, a, b);
    }

    @GameTest(template = "empty", batch = "m1")
    public static void difficultyTableMatchesDocumentedModes(GameTestHelper h) {
        DifficultyMode c = DifficultyModes.get().byId("btw:classic");
        h.assertTrue(c.getInt(DifficultyMode.STATUS_EFFECT_GAP) == 10, "classic gap 10");
        h.assertTrue(DifficultyModes.get().all().size() == 5, "five modes");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "modes_recipes")
    public static void recipeConditionsFollowTheDifficultyMode(GameTestHelper h) {
        var lvl = h.getLevel();
        setMode(h, "btw:standard");
        h.assertTrue(!io.github.neworangecatfish.btcf.recipe.RecipeConditions.value("CanMakeEasyStoneTools", lvl), "standard: no easy stone tools");
        h.assertTrue(!io.github.neworangecatfish.btcf.recipe.RecipeConditions.value("CanCraftTorchesFromCoal", lvl), "standard: no coal torches");
        setMode(h, "btw:classic");
        h.assertTrue(io.github.neworangecatfish.btcf.recipe.RecipeConditions.value("CanMakeEasyStoneTools", lvl), "classic: easy stone tools");
        h.assertTrue(io.github.neworangecatfish.btcf.recipe.RecipeConditions.value("CanCraftTorchesFromCoal", lvl), "classic: coal torches");
        setMode(h, "btw:standard");
        h.succeed();
    }
}
