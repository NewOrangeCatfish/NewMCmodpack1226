package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.death.PlayerDeathDrops;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.food.FoodRules;
import io.github.neworangecatfish.btcf.player.BtcfFoodData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** BTW food values, eating rules, cake and the player death drops, headless. Own batches (they swap global hooks and one test changes the mode). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FoodDeathGameTests {

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-food"));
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

    private static void finish(GameTestHelper h, ServerPlayer... players) {
        for (ServerPlayer p : players) {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    private static int count(GameTestHelper h, Item item) {
        int n = 0;
        List<ItemEntity> list = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(1, 1, 1))).inflate(6));
        for (ItemEntity e : list) {
            if (e.getItem().is(item)) {
                n += e.getItem().getCount();
            }
        }
        return n;
    }

    // ---- food values ----

    @GameTest(template = "empty", batch = "food")
    public static void foodPropertiesCarryBtwValues(GameTestHelper h) {
        FoodProperties beef = Items.BEEF.getFoodProperties();
        h.assertTrue(beef != null && beef.getNutrition() == 4, "raw beef shows 4 shanks (12 points)");
        h.assertTrue(beef.getEffects().size() == 1 && beef.getEffects().get(0).getFirst().getEffect() == MobEffects.HUNGER,
                "raw beef carries food poisoning");
        h.assertTrue(Math.abs(beef.getEffects().get(0).getSecond() - 0.5f) < 1e-6f, "chance 0.5");
        h.assertTrue(beef.getEffects().get(0).getFirst().getDuration() == 1200, "60 seconds");
        h.assertTrue(Items.COOKED_BEEF.getFoodProperties().getNutrition() == 5, "cooked beef 5");
        h.assertTrue(Items.COOKED_BEEF.getFoodProperties().getEffects().isEmpty(), "cooked beef is safe");
        h.assertTrue(Items.COOKIE.getFoodProperties().canAlwaysEat(), "cookie is always edible");
        h.assertTrue(Items.PUMPKIN_SEEDS.isEdible(), "pumpkin seeds are food in BTW");
        h.assertTrue(Items.ROTTEN_FLESH.getFoodProperties().getEffects().get(0).getSecond() > 0.79f, "rotten flesh poisons 80 percent");
        FoodProperties foul = item("btcf:foul_food").getFoodProperties();
        h.assertTrue(foul != null && foul.getEffects().get(0).getSecond() > 0.79f, "foul food poisons 80 percent");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "food")
    public static void everyTableFoodIsRegisteredAndEdible(GameTestHelper h) {
        int btcf = 0;
        for (String id : io.github.neworangecatfish.btcf.core.food.FoodTable.get().all().keySet()) {
            Item it = item(id);
            h.assertTrue(it != null && it != Items.AIR, id + " is registered");
            h.assertTrue(it.isEdible(), id + " is edible");
            if (id.startsWith("btcf:") && !id.startsWith("btcf:nm_")) { // nm_: Nightmare Mode's own
                btcf++;
            }
        }
        h.assertTrue(btcf == 43, "43 BTW foods, got " + btcf);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "food")
    public static void drinkableBucketsGiveTheirPointsWithoutTimesThree(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(10);
        d.hunger.setSaturation(0f);
        ItemStack choc = new ItemStack(item("btcf:milk_chocolate_bucket"));
        ItemStack left = choc.getItem().finishUsingItem(choc, h.getLevel(), p);
        h.assertTrue(left.is(Items.BUCKET), "an empty bucket is left");
        h.assertTrue(d.hunger.food() == 19, "chocolate milk 9 points (was 27), got " + d.hunger.food());
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(p, milk, 0, new ItemStack(Items.BUCKET)));
        h.assertTrue(d.hunger.food() == 25, "milk 6 points, got " + d.hunger.food());
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food")
    public static void eatingTableFoodGivesItsPoints(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(10);
        d.hunger.setSaturation(0f);
        p.getFoodData().eat(Items.COOKED_BEEF, new ItemStack(Items.COOKED_BEEF));
        h.assertTrue(d.hunger.food() == 25, "cooked beef 15 points, got " + d.hunger.food());
        p.getFoodData().eat(Items.CARROT, new ItemStack(Items.CARROT));
        h.assertTrue(d.hunger.food() == 28, "carrot 3 points, got " + d.hunger.food());
        p.getFoodData().eat(item("btcf:mashed_melon"), new ItemStack(item("btcf:mashed_melon")));
        h.assertTrue(d.hunger.food() == 30, "mashed melon 2 points, got " + d.hunger.food());
        p.getFoodData().eat(item("btcf:brown_mushroom"), new ItemStack(item("btcf:brown_mushroom")));
        h.assertTrue(d.hunger.food() == 31, "mushroom 1 point, got " + d.hunger.food());
        h.assertTrue(d.hunger.saturation() == 0f, "nothing overflowed, no saturation");
        // a food that BTW has no entry for: vanilla nutrition x 3
        p.getFoodData().eat(Items.DRIED_KELP, new ItemStack(Items.DRIED_KELP));
        h.assertTrue(d.hunger.food() == 34, "dried kelp 1 shank = 3 points, got " + d.hunger.food());
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food")
    public static void overeatingMakesFat(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(57);
        d.hunger.setSaturation(0f);
        p.getFoodData().eat(Items.COOKED_BEEF, new ItemStack(Items.COOKED_BEEF)); // 15 points, 3 fit, 12 excess, 0.25
        h.assertTrue(d.hunger.food() == 60, "full");
        h.assertTrue(Math.abs(d.hunger.saturation() - 1.0f) < 1e-4, "12 * 0.25 / 3 = 1, got " + d.hunger.saturation());
        d.hunger.setSaturation(0f);
        p.getFoodData().eat(Items.COOKIE, new ItemStack(Items.COOKIE)); // 3 points, all excess, saturation 1.0
        h.assertTrue(Math.abs(d.hunger.saturation() - 1.0f) < 1e-4, "cookie 3 * 1.0 / 3 = 1, got " + d.hunger.saturation());
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food", timeoutTicks = 200)
    public static void realEatingTakesAboutThirtyTwoTicks(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(20);
        d.hunger.setSaturation(0f);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF, 2));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(), "eating started");
        h.runAfterDelay(2, () -> {
            for (int i = 0; i < 40; i++) {
                p.doTick();
            }
            h.assertTrue(d.hunger.food() == 35, "20 + 15 = 35, got " + d.hunger.food());
            h.assertTrue(p.getMainHandItem().getCount() == 1, "one beef eaten");
            finish(h, p);
        });
    }

    @GameTest(template = "empty", batch = "food")
    public static void foodPoisoningStopsEatingAndMilk(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData.get(p).hunger.setFood(10);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(), "healthy player starts eating");
        p.stopUsingItem();
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertFalse(p.isUsingItem(), "food poisoned player cannot eat");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertFalse(p.isUsingItem(), "and cannot drink milk");
        p.removeAllEffects();
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(), "milk works again");
        finish(h, p);
    }

    // ---- cake ----

    @GameTest(template = "empty", batch = "food")
    public static void cakeGivesFourPointsAndLastsSixSlices(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(10);
        d.hunger.setSaturation(0f);
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, Blocks.CAKE);
        BlockPos abs = h.absolutePos(rel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int i = 1; i <= 5; i++) {
            InteractionResult r = p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(r.consumesAction(), "slice " + i + " eaten");
            h.assertTrue(d.hunger.food() == 10 + 4 * i, "food after slice " + i + ": " + d.hunger.food());
            h.assertTrue(h.getLevel().getBlockState(abs).is(Blocks.CAKE), "cake still there after slice " + i);
            h.assertTrue(h.getLevel().getBlockState(abs).getValue(CakeBlock.BITES) == i, "bites " + i);
        }
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getLevel().getBlockState(abs).isAir(), "cake gone after the sixth slice");
        h.assertTrue(d.hunger.food() == 34, "6 slices = 24 points");
        h.assertTrue(d.hunger.saturation() == 0f, "no saturation yet");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food")
    public static void cakeOverflowIsSaturationAndPoisonBlocksIt(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.hunger.setFood(58);
        d.hunger.setSaturation(0f);
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, Blocks.CAKE);
        BlockPos abs = h.absolutePos(rel);
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200));
        h.assertFalse(FoodRules.eatCakeSlice(p, abs, h.getLevel().getBlockState(abs)), "poisoned: no cake");
        h.assertTrue(d.hunger.food() == 58, "nothing eaten");
        p.removeAllEffects();
        h.assertTrue(FoodRules.eatCakeSlice(p, abs, h.getLevel().getBlockState(abs)), "healthy: cake");
        h.assertTrue(d.hunger.food() == 60, "full");
        h.assertTrue(Math.abs(d.hunger.saturation() - 2f * 4f / 3f) < 1e-4, "2 excess * 4.0 / 3, got " + d.hunger.saturation());
        finish(h, p);
    }

    // ---- death drops ----

    @GameTest(template = "empty", batch = "food_death")
    public static void mysteryMeatCountGrowsWithFat(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.lastAssignTime = 0;
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) == 2, "2 raw mystery meat at fat 0, got " + count(h, item("btcf:raw_mystery_meat")));
        d.levels[StatusCategory.FAT.ordinal()] = 5;
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) == 2 + 4, "plus 2 + 5/2 = 4 more, got " + count(h, item("btcf:raw_mystery_meat")));
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 0, "no head on a high roll");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food_death")
    public static void noMeatRightAfterHardcoreSpawn(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        long now = h.getLevel().getServer().overworld().getGameTime();
        d.lastAssignTime = Math.max(1, now - 100);
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) == 0, "inside the 10800 tick window: no meat");
        d.lastAssignTime = Math.max(1, now - 10800);
        if (now - 10800 < 1) {
            d.lastAssignTime = 0; // young test world: same as never assigned
        }
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) == 2, "window over: meat");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "foodBeaconMeat")
    public static void beaconSquidAndFireChangeTheMeat(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData.get(p).lastAssignTime = 0;
        p.setSecondsOnFire(5);
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        h.assertTrue(count(h, item("btcf:burned_meat")) == 2, "burning in standard mode: burned meat");
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) == 0, "no raw meat");
        var oldBound = PlayerDeathDrops.boundBeacon;
        PlayerDeathDrops.boundBeacon = pl -> true;
        try {
            PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
            h.assertTrue(count(h, Items.ROTTEN_FLESH) == 2, "bound beacon: rotten flesh, even when burning");
            PlayerDeathDrops.headCrabbedSquid = pl -> true;
            PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
            h.assertTrue(count(h, Items.ROTTEN_FLESH) == 2, "head-crabbed squid: no new meat");
        } finally {
            PlayerDeathDrops.boundBeacon = oldBound;
            PlayerDeathDrops.headCrabbedSquid = pl -> false;
        }
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food_mode")
    public static void relaxedModeDropsCookedMeatWhenBurning(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        MinecraftServer server = h.getLevel().getServer();
        DifficultyData.get(server).set(DifficultyModes.get().byId("btw:relaxed"));
        try {
            BtcfPlayerData.get(p).lastAssignTime = 0;
            p.setSecondsOnFire(5);
            PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
            h.assertTrue(count(h, item("btcf:cooked_mystery_meat")) == 2, "relaxed: cooked mystery meat");
        } finally {
            DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
        }
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "food_death")
    public static void headDropsOnLowRollLootingOrBattleaxe(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData.get(p).lastAssignTime = 1; // inside the window or not, we only look at heads
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 4);
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 1, "roll 4 drops a head");
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 5);
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 1, "roll 5 does not");
        PlayerDeathDrops.drops(p, p.damageSources().generic(), 3, 7);
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 2, "looting 3 turns 7 into 4");
        ServerPlayer killer = survivalPlayer(h);
        killer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("btcf:battleaxe")));
        DamageSource byAxe = p.damageSources().playerAttack(killer);
        PlayerDeathDrops.drops(p, byAxe, 0, 199);
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 3, "battleaxe always takes the head");
        killer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        PlayerDeathDrops.drops(p, p.damageSources().playerAttack(killer), 0, 199);
        h.assertTrue(count(h, Items.PLAYER_HEAD) == 3, "a sword does not");
        // the head names its owner
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(1, 1, 1))).inflate(6))) {
            if (e.getItem().is(Items.PLAYER_HEAD)) {
                h.assertTrue("btcf-food".equals(e.getItem().getTag().getString("SkullOwner")), "head is owned by the dead player");
            }
        }
        finish(h, p, killer);
    }

    @GameTest(template = "empty", batch = "food_death")
    public static void realDeathDropsMeatThroughTheEvent(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BtcfPlayerData.get(p).lastAssignTime = 0;
        p.kill();
        h.assertTrue(p.isDeadOrDying(), "player died");
        h.assertTrue(count(h, item("btcf:raw_mystery_meat")) >= 2, "the death event dropped meat, got " + count(h, item("btcf:raw_mystery_meat")));
        finish(h, p);
    }
}
