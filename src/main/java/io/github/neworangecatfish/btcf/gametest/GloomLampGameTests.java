package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import io.github.neworangecatfish.btcf.lamp.GloomLampBlock;
import io.github.neworangecatfish.btcf.lamp.GloomLampBlockEntity;
import io.github.neworangecatfish.btcf.lamp.GloomLampRegistry;
import io.github.neworangecatfish.btcf.lamp.GloomLampWards;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Gloom Lamp: power, light, ward, spawn denial, upgrades. Own batch so the default batch timing stays as it was. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GloomLampGameTests {
    private static final String BATCH = "gloom_lamp";
    // Tests of one batch run at the same time in neighbouring arenas, and a lit lamp's ward reaches the next arena. The tests that
    // need "no ward here" and the 48 block ward get a batch of their own.
    private static final String DARK = "gloom_lamp_dark";
    private static final String WIDE = "gloom_lamp_wide";
    private static final String FAR = "gloom_lamp_far";
    private static final BlockPos LAMP = new BlockPos(2, 1, 2);

    private static GloomLampBlockEntity place(GameTestHelper h, int energy) {
        h.setBlock(LAMP, GloomLampRegistry.GLOOM_LAMP.get().defaultBlockState());
        GloomLampBlockEntity be = (GloomLampBlockEntity) h.getBlockEntity(LAMP);
        be.setEnergy(energy);
        return be;
    }

    private static Event.Result check(GameTestHelper h, EntityType<? extends Mob> type, BlockPos rel, MobSpawnType spawn) {
        Mob mob = type.create(h.getLevel());
        BlockPos at = h.absolutePos(rel);
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        var ev = new GloomLampWardProbe().fire(mob, h, spawn);
        return ev.getResult();
    }

    /** Posts the real event on the Forge bus, like the game does, so the registered handler is what is tested. */
    private static final class GloomLampWardProbe {
        MobSpawnEvent.PositionCheck fire(Mob mob, GameTestHelper h, MobSpawnType spawn) {
            var ev = new MobSpawnEvent.PositionCheck(mob, h.getLevel(), spawn, null);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(ev);
            return ev;
        }
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void poweredLampIsLitAndRegistersItsWard(GameTestHelper h) {
        GloomLampBlockEntity be = place(h, 2000);
        h.runAfterDelay(4, () -> {
            h.assertTrue(h.getBlockState(LAMP).getValue(GloomLampBlock.LIT), "lamp is lit with power");
            h.assertTrue(be.lit(), "block entity says lit");
            h.assertTrue(h.getBlockState(LAMP).getLightEmission(h.getLevel(), h.absolutePos(LAMP)) == 15, "light level 15");
            BlockPos abs = h.absolutePos(LAMP);
            h.assertTrue(GloomLampWards.covers(h.getLevel(), abs.getX() + 10.5, abs.getY(), abs.getZ() + 0.5), "10 blocks away is inside the 16 block ward");
            h.assertTrue(!GloomLampWards.covers(h.getLevel(), abs.getX() + 30.5, abs.getY(), abs.getZ() + 0.5), "30 blocks away is outside");
            h.assertTrue(be.energy() < 2000, "it burns energy");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = DARK)
    public static void lampWithoutPowerStaysDark(GameTestHelper h) {
        GloomLampBlockEntity be = place(h, 0);
        h.runAfterDelay(4, () -> {
            h.assertTrue(!h.getBlockState(LAMP).getValue(GloomLampBlock.LIT), "no power, no light");
            h.assertTrue(!be.lit(), "not lit");
            BlockPos abs = h.absolutePos(LAMP);
            h.assertTrue(!GloomLampWards.covers(h.getLevel(), abs.getX() + 3.5, abs.getY(), abs.getZ() + 0.5), "no ward without power");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void litLampDeniesOnlyHostileNaturalSpawnsInsideTheWard(GameTestHelper h) {
        place(h, 3000);
        h.runAfterDelay(4, () -> {
            BlockPos near = new BlockPos(3, 1, 2); // next to the lamp: inside the 3x3 spawn block
            h.assertTrue(check(h, EntityType.ZOMBIE, new BlockPos(7, 1, 2), MobSpawnType.NATURAL) != Event.Result.DENY, "5 blocks out is inside the gloom ward but spawns are allowed");
            h.assertTrue(check(h, EntityType.ZOMBIE, near, MobSpawnType.NATURAL) == Event.Result.DENY, "zombie natural spawn inside the ward is denied");
            h.assertTrue(check(h, EntityType.CREEPER, near, MobSpawnType.CHUNK_GENERATION) == Event.Result.DENY, "creeper at chunk generation is denied");
            h.assertTrue(check(h, EntityType.COW, near, MobSpawnType.NATURAL) != Event.Result.DENY, "a cow is not hostile");
            h.assertTrue(check(h, EntityType.ZOMBIE, near, MobSpawnType.SPAWNER) != Event.Result.DENY, "a spawner block still works");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = FAR)
    public static void spawnsOutsideTheWardAreUntouched(GameTestHelper h) {
        place(h, 3000);
        h.runAfterDelay(4, () -> {
            h.assertTrue(check(h, EntityType.ZOMBIE, new BlockPos(3, 1, 2), MobSpawnType.NATURAL) == Event.Result.DENY, "inside is denied");
            h.assertTrue(check(h, EntityType.ZOMBIE, new BlockPos(2, 80, 2), MobSpawnType.NATURAL) != Event.Result.DENY, "80 blocks above nothing changes");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = DARK)
    public static void darkLampDeniesNothing(GameTestHelper h) {
        place(h, 0);
        h.runAfterDelay(4, () -> {
            h.assertTrue(check(h, EntityType.ZOMBIE, new BlockPos(3, 1, 2), MobSpawnType.NATURAL) != Event.Result.DENY, "an unpowered lamp has no ward");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = WIDE)
    public static void upgradesWidenTheWardAndCutTheDraw(GameTestHelper h) {
        GloomLampBlockEntity be = place(h, 5000);
        for (int i = 0; i < 6; i++) {
            be.addSpeedUpgrade();
            be.addEnergyUpgrade();
        }
        h.assertTrue(be.speedUpgrades() == 4 && be.energyUpgrades() == 4, "upgrades stop at 4");
        h.assertTrue(be.radius() == GloomLampRules.radius(4) && be.radius() == 48, "radius 48, was " + be.radius());
        h.assertTrue(be.draw() < GloomLampRules.DRAW_DAY * 2, "draw shrinks with energy upgrades");
        h.runAfterDelay(4, () -> {
            BlockPos abs = h.absolutePos(LAMP);
            h.assertTrue(GloomLampWards.covers(h.getLevel(), abs.getX() + 40.5, abs.getY(), abs.getZ() + 0.5), "40 blocks is inside the 48 ward");
            h.assertTrue(check(h, EntityType.ZOMBIE, new BlockPos(30, 1, 2), MobSpawnType.NATURAL) != Event.Result.DENY, "upgrades do not widen the spawn block: nightmare " + io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() + ", magic " + io.github.neworangecatfish.btcf.nightmare.NightmareToggles.magicMonsters() + ", lamps " + GloomLampWards.count(h.getLevel()) + ", blocked by lamp " + GloomLampWards.blocksSpawns(h.getLevel(), h.absolutePos(new BlockPos(30, 1, 2)).getX() + 0.5, h.absolutePos(LAMP).getY(), h.absolutePos(LAMP).getZ() + 0.5) + ", below " + h.getLevel().getBlockState(h.absolutePos(new BlockPos(30, 0, 2))));
            be.dropUpgrades();
            h.assertTrue(be.speedUpgrades() == 0 && be.energyUpgrades() == 0, "upgrades handed back");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void energyComesInFromAnySideAndNeverOut(GameTestHelper h) {
        GloomLampBlockEntity be = place(h, 0);
        var cap = be.getCapability(ForgeCapabilities.ENERGY, net.minecraft.core.Direction.NORTH).orElseThrow(() -> new AssertionError("no energy capability"));
        h.assertTrue(cap.canReceive() && !cap.canExtract(), "input only");
        h.assertTrue(cap.receiveEnergy(5000, false) == GloomLampRules.MAX_RECEIVE, "input is capped at " + GloomLampRules.MAX_RECEIVE + " FE per call");
        h.assertTrue(cap.extractEnergy(100, false) == 0, "nothing comes out");
        h.assertTrue(cap.getMaxEnergyStored() == GloomLampRules.CAPACITY, "capacity");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void redstoneSwitchesTheLampOff(GameTestHelper h) {
        GloomLampBlockEntity be = place(h, 5000);
        h.setBlock(LAMP.east(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(25, () -> {
            h.assertTrue(!be.lit(), "a redstone signal turns it off");
            h.assertTrue(be.energy() > 4800, "and it saves its energy");
            h.setBlock(LAMP, net.minecraft.world.level.block.Blocks.AIR);
            h.succeed();
        });
    }
}
