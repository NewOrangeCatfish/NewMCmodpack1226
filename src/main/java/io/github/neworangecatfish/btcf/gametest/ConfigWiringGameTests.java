package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.item.ItemBuoyancy;
import io.github.neworangecatfish.btcf.power.GearBoxBlock;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.snow.SnowRework;
import io.github.neworangecatfish.btcf.worldgen.GhastSpawns;
import io.github.neworangecatfish.btcf.worldgen.SpawnRules;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Config options that change behaviour: each test flips the option, checks the effect, and puts the old value back. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConfigWiringGameTests {
    private static final String BATCH = "configwiring";

    private static boolean setBool(ForgeConfigSpec spec, String key, boolean value) {
        ForgeConfigSpec.BooleanValue v = (ForgeConfigSpec.BooleanValue) spec.getValues().get(key);
        boolean old = v.get();
        v.set(value);
        return old;
    }

    private static BlockState snow(int layers) {
        return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
    }

    /** Snow rework off (BTW default): the random tick does nothing here; on: block light melts one layer. */
    @GameTest(batch = BATCH, template = "power_arena")
    public static void snowReworkFollowsTheConfig(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, snow(3));
        h.setBlock(at.east(), Blocks.LIGHT.defaultBlockState());
        // the light engine runs on its own thread: wait for the light to arrive instead of counting ticks
        h.startSequence().thenWaitUntil(() -> h.assertTrue(
                h.getLevel().getBrightness(LightLayer.BLOCK, h.absolutePos(at)) > 11, "the light has arrived"))
                .thenExecute(() -> {
            ServerLevel level = h.getLevel();
            BlockPos abs = h.absolutePos(at);
            boolean old = setBool(BtcfConfig.COMMON_SPEC, "general.enable-snow-rework", false);
            try {
                h.assertTrue(!SnowRework.randomTick(level, abs, level.getBlockState(abs)), "off: the rework does not take the tick");
                h.assertTrue(level.getBlockState(abs).getValue(SnowLayerBlock.LAYERS) == 3, "off: layers stay 3");
                setBool(BtcfConfig.COMMON_SPEC, "general.enable-snow-rework", true);
                h.assertTrue(SnowRework.randomTick(level, abs, level.getBlockState(abs)), "on: the rework takes the tick");
                h.assertTrue(level.getBlockState(abs).getValue(SnowLayerBlock.LAYERS) == 2, "on: 3 layers melt to 2");
            } finally {
                setBool(BtcfConfig.COMMON_SPEC, "general.enable-snow-rework", old);
            }
        }).thenSucceed();
    }

    /** A gear box with no input power turns off after 9 ticks, or after 10 with disable-gear-box-power-drain. */
    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 200)
    public static void gearBoxDrainOptionLengthensTurnOff(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockState on = PowerRegistry.GEAR_BOX.get().defaultBlockState().setValue(GearBoxBlock.FACING, Direction.WEST).setValue(GearBoxBlock.ON, true);
        boolean old = setBool(BtcfConfig.COMMON_SPEC, "general.disable-gear-box-power-drain", false);
        long[] t = new long[4];
        t[0] = h.getTick();
        h.setBlock(pos, on);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(!h.getBlockState(pos).getValue(GearBoxBlock.ON), "drain on: turns off"))
                .thenExecute(() -> {
                    t[1] = h.getTick();
                    setBool(BtcfConfig.COMMON_SPEC, "general.disable-gear-box-power-drain", true);
                    t[2] = h.getTick();
                    h.setBlock(pos, on);
                })
                .thenWaitUntil(() -> h.assertTrue(!h.getBlockState(pos).getValue(GearBoxBlock.ON), "drain off: turns off"))
                .thenExecute(() -> {
                    t[3] = h.getTick();
                    setBool(BtcfConfig.COMMON_SPEC, "general.disable-gear-box-power-drain", old);
                    long withDrain = t[1] - t[0];
                    long without = t[3] - t[2];
                    h.assertTrue(without == withDrain + 1, "turn-off takes one tick longer with the option: " + withDrain + " vs " + without);
                })
                .thenSucceed();
    }

    /** Ghast weight triples in the Nether with increase-ghast-spawns; the same rows stay alone in the overworld and with the option off. */
    @GameTest(batch = BATCH, template = "power_arena")
    public static void ghastSpawnOptionTriplesTheNetherWeight(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        List<MobSpawnSettings.SpawnerData> vanilla = List.of(
                new MobSpawnSettings.SpawnerData(EntityType.GHAST, 50, 4, 4),
                new MobSpawnSettings.SpawnerData(EntityType.ZOMBIFIED_PIGLIN, 100, 4, 4));
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        h.assertTrue(nether != null, "the Nether is loaded");
        boolean old = setBool(BtcfConfig.COMMON_SPEC, "general.increase-ghast-spawns", false);
        try {
            var offEvent = new LevelEvent.PotentialSpawns(nether, MobCategory.MONSTER, pos, WeightedRandomList.create(vanilla));
            SpawnRules.onPotentialSpawns(offEvent);
            h.assertTrue(SpawnRules.rows(offEvent, EntityType.GHAST).get(0).getWeight().asInt() == 50, "off: ghast weight 50");
            setBool(BtcfConfig.COMMON_SPEC, "general.increase-ghast-spawns", true);
            var onEvent = new LevelEvent.PotentialSpawns(nether, MobCategory.MONSTER, pos, WeightedRandomList.create(vanilla));
            SpawnRules.onPotentialSpawns(onEvent);
            var ghast = SpawnRules.rows(onEvent, EntityType.GHAST);
            h.assertTrue(ghast.size() == 1 && ghast.get(0).getWeight().asInt() == 150, "on: ghast weight 150");
            h.assertTrue(ghast.get(0).minCount == 4 && ghast.get(0).maxCount == 4, "group size kept");
            h.assertTrue(SpawnRules.rows(onEvent, EntityType.ZOMBIFIED_PIGLIN).get(0).getWeight().asInt() == 100, "other rows kept");
            var overworld = new LevelEvent.PotentialSpawns(h.getLevel(), MobCategory.MONSTER, pos, WeightedRandomList.create(vanilla));
            SpawnRules.onPotentialSpawns(overworld);
            h.assertTrue(SpawnRules.rows(overworld, EntityType.GHAST).get(0).getWeight().asInt() == 50, "overworld untouched");
            h.assertTrue(GhastSpawns.chanceBound(true) < GhastSpawns.chanceBound(false), "spawn roll is easier");
        } finally {
            setBool(BtcfConfig.COMMON_SPEC, "general.increase-ghast-spawns", old);
        }
        h.succeed();
    }

    private static ItemEntity dropIntoWater(GameTestHelper h, String item) {
        BlockPos pool = new BlockPos(2, 1, 2);
        for (int dy = 0; dy < 4; dy++) h.setBlock(pool.above(dy), Blocks.WATER);
        BlockPos abs = h.absolutePos(pool);
        ItemEntity e = new ItemEntity(h.getLevel(), abs.getX() + 0.5, abs.getY() + 2.5, abs.getZ() + 0.5, new ItemStack(BtcfItems.get(item)));
        e.setDeltaMovement(0, 0, 0);
        e.setNoPickUpDelay();
        h.getLevel().addFreshEntity(e);
        return e;
    }

    /** Hardcore buoy on: a non-buoyant btcf item sinks; a buoyant one still rises. Off: the non-buoyant item floats up like vanilla. */
    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 200)
    public static void hardcoreBuoyMakesNonBuoyantItemsSink(GameTestHelper h) {
        h.assertTrue(ItemBuoyancy.of(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(BtcfItems.get("cement_bucket"))) == ItemBuoyancy.Kind.SINKS, "cement bucket is non-buoyant");
        h.assertTrue(ItemBuoyancy.of(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(BtcfItems.get("hemp_seeds"))) == ItemBuoyancy.Kind.BUOYANT, "hemp seeds are buoyant");
        boolean old = setBool(BtcfConfig.COMMON_SPEC, "general.hardcore-buoy", true);
        ItemEntity sinker = dropIntoWater(h, "cement_bucket");
        ItemEntity floater = dropIntoWater(h, "hemp_seeds");
        double start = sinker.getY();
        h.runAfterDelay(40, () -> {
            try {
                h.assertTrue(sinker.getY() < start - 0.8, "on: cement bucket sank from " + start + " to " + sinker.getY());
                h.assertTrue(floater.getY() > start + 0.2, "on: hemp seeds rose from " + start + " to " + floater.getY());
                setBool(BtcfConfig.COMMON_SPEC, "general.hardcore-buoy", false);
                ItemEntity offSinker = dropIntoWater(h, "cement_bucket");
                double offStart = offSinker.getY();
                h.runAfterDelay(40, () -> {
                    try {
                        h.assertTrue(offSinker.getY() > offStart + 0.2, "off: cement bucket rises like vanilla, " + offStart + " to " + offSinker.getY());
                    } finally {
                        setBool(BtcfConfig.COMMON_SPEC, "general.hardcore-buoy", old);
                    }
                    h.succeed();
                });
            } catch (RuntimeException ex) {
                setBool(BtcfConfig.COMMON_SPEC, "general.hardcore-buoy", old);
                throw ex;
            }
        });
    }
}
