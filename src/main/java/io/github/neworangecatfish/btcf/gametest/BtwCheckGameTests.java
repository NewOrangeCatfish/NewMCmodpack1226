package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.brick.BrickRegistry;
import io.github.neworangecatfish.btcf.brick.CrudeBrickBlockEntity;
import io.github.neworangecatfish.btcf.endgame.AirRules;
import io.github.neworangecatfish.btcf.misc.BedrockSpawnEvents;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.worldgen.SpawnerDecay;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Rules added by the check of Better Than Wolves' own features. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BtwCheckGameTests {
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-check"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    @GameTest(template = "empty", batch = "btwcheck_spawner")
    public static void aSpawnerWearsOutAfterSixtyFourMobs(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = survivalPlayer(h);
        try {
            BlockPos rel = new BlockPos(4, 2, 4);
            h.setBlock(rel, Blocks.SPAWNER);
            BlockPos at = h.absolutePos(rel);
            SpawnerBlockEntity be = (SpawnerBlockEntity) level.getBlockEntity(at);
            BaseSpawner spawner = be.getSpawner();
            // an armour stand has no spawn rules of its own, so only the spawner decides
            CompoundTag entity = new CompoundTag();
            entity.putString("id", "minecraft:armor_stand");
            CompoundTag data = new CompoundTag();
            data.put("entity", entity);
            CompoundTag tag = new CompoundTag();
            tag.put("SpawnData", data);
            tag.putShort("SpawnCount", (short) 4);
            tag.putShort("MaxNearbyEntities", (short) 200);
            tag.putShort("SpawnRange", (short) 2);
            tag.putShort("RequiredPlayerRange", (short) 16);
            tag.putShort(SpawnerDecay.TAG, (short) (SpawnerDecay.CAPACITY - 2));
            AABB around = new AABB(at).inflate(8);
            int before = level.getEntitiesOfClass(ArmorStand.class, around).size();
            spawner.load(level, at, tag);
            for (int i = 0; i < 40; i++) {
                // Delay 0 spawns on this tick; the load keeps the count the spawner has reached
                tag.putShort("Delay", (short) 0);
                tag.putShort(SpawnerDecay.TAG, (short) ((SpawnerDecay.Counted) spawner).btcf$spawned());
                spawner.load(level, at, tag);
                spawner.serverTick(level, at);
            }
            int made = level.getEntitiesOfClass(ArmorStand.class, around).size() - before;
            h.assertTrue(made == 2, "only the last two of the 64 may still appear, got " + made);
            h.assertTrue(((SpawnerDecay.Counted) spawner).btcf$decayed(), "the spawner is worn out");
            CompoundTag saved = be.saveWithoutMetadata();
            h.assertTrue(saved.getShort(SpawnerDecay.TAG) == SpawnerDecay.CAPACITY, "the count is saved with the block, was " + saved);
            level.getEntitiesOfClass(ArmorStand.class, around).forEach(ArmorStand::discard);
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "btwcheck_spawnsurface")
    public static void noMonstersOnPumpkinsHayOrThatch(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        BlockPos at = h.absolutePos(floor.above());
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        var cow = EntityType.COW.create(h.getLevel());
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        cow.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        // gourds fall when nothing holds them up
        h.setBlock(floor.below(), Blocks.STONE);
        for (Block b : new Block[] {Blocks.PUMPKIN, Blocks.MELON, Blocks.HAY_BLOCK, Blocks.MYCELIUM, BtcfBlocks.get("thatch"),
                BtcfBlocks.get("fresh_pumpkin"), Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.CRAFTING_TABLE, Blocks.BOOKSHELF,
                Blocks.WHITE_WOOL, BtcfBlocks.get("wicker_block"), BtcfBlocks.get("hamper")}) {
            h.setBlock(floor, b);
            var monster = new MobSpawnEvent.PositionCheck(zombie, h.getLevel(), MobSpawnType.NATURAL, null);
            new BedrockSpawnEvents().onCheck(monster);
            h.assertTrue(monster.getResult() == Event.Result.DENY, "no monster on " + b);
            var animal = new MobSpawnEvent.PositionCheck(cow, h.getLevel(), MobSpawnType.NATURAL, null);
            new BedrockSpawnEvents().onCheck(animal);
            h.assertTrue(animal.getResult() == Event.Result.DEFAULT, "animals are left alone on " + b);
        }
        h.setBlock(floor, Blocks.STONE);
        var stone = new MobSpawnEvent.PositionCheck(zombie, h.getLevel(), MobSpawnType.NATURAL, null);
        new BedrockSpawnEvents().onCheck(stone);
        h.assertTrue(stone.getResult() == Event.Result.DEFAULT, "stone leaves the spawn alone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "btwcheck_air")
    public static void airComesBackLateAndASoulforgedHelmSavesIt(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        try {
            BlockPos feet = new BlockPos(2, 2, 2);
            h.setBlock(feet.below(), Blocks.STONE);
            Vec3 at = h.absoluteVec(new Vec3(2.5, 2.0, 2.5));
            p.teleportTo(h.getLevel(), at.x, at.y, at.z, 0f, 0f);
            h.setBlock(feet, Blocks.WATER);
            h.setBlock(feet.above(), Blocks.WATER);
            p.setAirSupply(300);
            for (int i = 0; i < 60; i++) p.baseTick();
            h.assertTrue(p.getAirSupply() == 240, "bare head: one air a tick, left " + p.getAirSupply());

            ItemStack helm = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "plate_helmet")));
            helm.enchant(Enchantments.RESPIRATION, 3);
            p.setItemSlot(EquipmentSlot.HEAD, helm);
            p.setAirSupply(300);
            for (int i = 0; i < 200; i++) p.baseTick();
            // 1 in 10 for level 3: about 20 of 200; vanilla's 1 in 4 would be about 50
            int used = 300 - p.getAirSupply();
            h.assertTrue(used > 3 && used < 40, "Respiration III in a soulforged helm used " + used);

            p.setAirSupply(100);
            h.setBlock(feet, Blocks.AIR);
            h.setBlock(feet.above(), Blocks.AIR);
            for (int i = 0; i < AirRules.REFILL_DELAY; i++) p.baseTick();
            h.assertTrue(p.getAirSupply() == 100, "no air for the first second, has " + p.getAirSupply());
            p.baseTick();
            h.assertTrue(p.getAirSupply() == 100 + AirRules.REFILL_PER_TICK, "then 11 a tick, has " + p.getAirSupply());
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "btwcheck_brick")
    public static void aClayBrickDriesInRealSunlight(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long time = level.getDayTime();
        ServerPlayer p = survivalPlayer(h);
        try {
            BlockPos floor = new BlockPos(3, 1, 3);
            BlockPos rel = floor.above();
            h.setBlock(floor, Blocks.STONE);
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
            level.setDayTime(6000L);
            level.updateSkyBrightness();

            ItemStack clay = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "unfired_crude_brick")));
            p.setItemInHand(InteractionHand.MAIN_HAND, clay);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(floor)), Direction.UP, h.absolutePos(floor), false);
            clay.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
            BlockPos at = h.absolutePos(rel);
            h.assertTrue(level.getBlockState(at).is(BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get()), "the wet brick is placed");
            CrudeBrickBlockEntity be = (CrudeBrickBlockEntity) level.getBlockEntity(at);

            level.setDayTime(18000L);
            level.updateSkyBrightness();
            h.assertTrue(!CrudeBrickBlockEntity.isSunny(level, at), "no drying at night");
            level.setDayTime(6000L);
            level.updateSkyBrightness();
            h.assertTrue(CrudeBrickBlockEntity.isSunny(level, at), "an open brick at noon is in full sun");

            be.setCounter(100);
            level.setRainLevel(1.0F);
            level.updateSkyBrightness();
            CrudeBrickBlockEntity.serverTick(level, at, level.getBlockState(at), be);
            h.assertTrue(be.counter() == 100 - CrudeBrickBlockEntity.RAIN_DECAY, "rain undoes 10 a tick, counter " + be.counter());
            level.setRainLevel(0.0F);
            level.updateSkyBrightness();

            be.setCounter(0);
            for (int i = 0; i < CrudeBrickBlockEntity.TIME_TO_COOK - 1; i++) {
                CrudeBrickBlockEntity.serverTick(level, at, level.getBlockState(at), be);
            }
            h.assertTrue(level.getBlockState(at).is(BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get()), "still wet one tick early");
            CrudeBrickBlockEntity.serverTick(level, at, level.getBlockState(at), be);
            h.assertTrue(level.getBlockState(at).is(BrickRegistry.PLACED_BRICK.get()), "dry after its sunny ticks");
        } finally {
            level.setDayTime(time);
            level.updateSkyBrightness();
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** BTW: bone meal tossed onto the soil (by hand or a dispenser) fertilizes it, one from the stack. */
    @GameTest(template = "empty", batch = "btwcheck_tossed_bonemeal")
    public static void tossedBoneMealFertilizesFarmlandAndPlanters(GameTestHelper h) {
        BlockPos farmland = new BlockPos(1, 2, 1);
        BlockPos planter = new BlockPos(1, 2, 3);
        BlockPos[] soil = {farmland, planter};
        String[] plain = {"farmland", "planter_soil"};
        net.minecraft.world.entity.item.ItemEntity[] meal = new net.minecraft.world.entity.item.ItemEntity[2];
        for (int i = 0; i < 2; i++) {
            h.setBlock(soil[i].below(), Blocks.STONE);
            h.setBlock(soil[i], BtcfBlocks.get(plain[i]));
            meal[i] = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(),
                    h.absolutePos(soil[i]).getX() + 0.5, h.absolutePos(soil[i]).getY() + 1.1,
                    h.absolutePos(soil[i]).getZ() + 0.5, new ItemStack(net.minecraft.world.item.Items.BONE_MEAL, 3), 0, 0, 0);
            h.getLevel().addFreshEntity(meal[i]);
        }
        h.runAfterDelay(30, () -> {
            h.assertBlockPresent(BtcfBlocks.get("fertilized_farmland"), farmland);
            h.assertBlockPresent(BtcfBlocks.get("planter_soil_fertilized"), planter);
            for (net.minecraft.world.entity.item.ItemEntity item : meal) {
                h.assertTrue(item.getItem().getCount() == 2, "one bone meal is used, left " + item.getItem().getCount());
                item.discard();
            }
            h.succeed();
        });
    }

    /** BTW: alone, being cast somewhere new after a death skips to the next morning; dying again at once does not. */
    @GameTest(template = "empty", batch = "btwcheck_morning", timeoutTicks = 400)
    public static void aLonePlayerWakesOnTheNextMorning(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        long time = level.getDayTime();
        // players earlier tests left online would count as company
        java.util.List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-morning"));
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        server.getPlayerList().placeNewPlayer(c, p);
        try {
            BtcfPlayerData.get(p).lastAssignTime = 0;
            level.setDayTime(24000L * 5 + 13000L);
            HardcoreSpawn.onRespawn(new PlayerEvent.PlayerRespawnEvent(p, false));
            h.assertTrue(level.getDayTime() == 24000L * 6, "the next morning, day time " + level.getDayTime());
            level.setDayTime(24000L * 6 + 13000L);
            HardcoreSpawn.onRespawn(new PlayerEvent.PlayerRespawnEvent(p, false));
            h.assertTrue(level.getDayTime() == 24000L * 6 + 13000L, "a second death at once keeps the time " + level.getDayTime());
        } finally {
            level.setDayTime(time);
            server.getPlayerList().remove(p);
        }
        h.succeed();
    }
}

