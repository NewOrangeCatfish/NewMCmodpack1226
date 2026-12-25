package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.AnimalHunger;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.DireWolf;
import io.github.neworangecatfish.btcf.mob.HungerCap;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import io.github.neworangecatfish.btcf.mob.MobDropManager;
import io.github.neworangecatfish.btcf.mob.MobModEvents;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.github.neworangecatfish.btcf.villager.TradeData;
import io.github.neworangecatfish.btcf.villager.TradeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Headless tests of the mob and villager port. Run with tools/run_gametests.sh. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MobGameTests {
    private static final BlockPos POS = new BlockPos(0, 1, 0);

    private static void near(GameTestHelper h, double expected, double actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 1e-4, what + ": expected " + expected + " but was " + actual);
    }

    // ---------------------------------------------------------------- data loaded

    @GameTest(template = "empty")
    public static void dataIsLoaded(GameTestHelper helper) {
        helper.assertTrue(MobDropManager.INSTANCE.ruleCount() == 33, "33 mob drop rules, got " + MobDropManager.INSTANCE.ruleCount());
        helper.assertTrue(MobModEvents.appliedAttributes() == 38, "38 attribute values applied, got " + MobModEvents.appliedAttributes());
        int top = 0;
        for (String name : BtcfVillagers.PROFESSIONS) {
            TradeData.Profession p = TradeManager.INSTANCE.profession(name);
            helper.assertTrue(p != null, "trade table for " + name);
            top += p.trades.size();
            helper.assertTrue(!p.playablePool().isEmpty(), name + " has playable trades with the items that exist now");
        }
        helper.assertTrue(top == 145, "145 trades in total, got " + top);
        helper.succeed();
    }

    // ---------------------------------------------------------------- attributes

    @GameTest(template = "empty")
    public static void direWolfStats(GameTestHelper helper) {
        DireWolf w = helper.spawnWithNoFreeWill(BtcfMobs.DIRE_WOLF.get(), POS);
        near(helper, 40.0, w.getMaxHealth(), "max health");
        near(helper, 0.45, w.getAttributeValue(Attributes.MOVEMENT_SPEED), "speed");
        near(helper, 6.0, w.getAttributeValue(Attributes.ATTACK_DAMAGE), "attack");
        near(helper, 32.0, w.getAttributeValue(Attributes.FOLLOW_RANGE), "follow range");
        near(helper, 0.9, w.getBbWidth(), "width");
        near(helper, 1.2, w.getBbHeight(), "height");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jungleSpiderStatsAndBite(GameTestHelper helper) {
        JungleSpider s = helper.spawnWithNoFreeWill(BtcfMobs.JUNGLE_SPIDER.get(), POS);
        near(helper, 10.0, s.getMaxHealth(), "max health");
        near(helper, 0.7, s.getBbWidth(), "width");
        near(helper, 0.5, s.getBbHeight(), "height");
        helper.assertTrue(!s.causeFallDamage(10, 1, helper.getLevel().damageSources().fall()), "no fall damage");
        Player p = helper.makeMockPlayer();
        helper.getLevel().getServer().getWorldData().setDifficulty(net.minecraft.world.Difficulty.NORMAL);
        s.doHurtTarget(p);
        helper.assertTrue(p.hasEffect(MobEffects.POISON), "bite poisons");
        helper.assertTrue(p.getEffect(MobEffects.POISON).getDuration() <= 3 * 20, "3 s of poison on normal");
        helper.assertTrue(p.hasEffect(MobEffects.HUNGER), "bite adds hunger");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaMobsGetBtcfAttributes(GameTestHelper helper) {
        near(helper, 15.0, helper.spawnWithNoFreeWill(EntityType.COW, POS).getMaxHealth(), "cow health");
        near(helper, 0.2, helper.spawnWithNoFreeWill(EntityType.COW, POS).getAttributeValue(Attributes.MOVEMENT_SPEED), "cow speed");
        near(helper, 10.0, helper.spawnWithNoFreeWill(EntityType.PIG, POS).getMaxHealth(), "pig health");
        near(helper, 4.0, helper.spawnWithNoFreeWill(EntityType.CHICKEN, POS).getMaxHealth(), "chicken health");
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, POS);
        near(helper, 0.45, wolf.getAttributeValue(Attributes.MOVEMENT_SPEED), "wolf speed");
        near(helper, 20.0, wolf.getMaxHealth(), "wolf health");
        near(helper, 4.0, wolf.getAttributeValue(Attributes.ATTACK_DAMAGE), "wolf attack");
        near(helper, 100.0, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, POS).getMaxHealth(), "iron golem health");
        near(helper, 26.0, helper.spawnWithNoFreeWill(EntityType.WITCH, POS).getMaxHealth(), "witch health");
        near(helper, 40.0, helper.spawnWithNoFreeWill(EntityType.ENDERMAN, POS).getMaxHealth(), "enderman health");
        near(helper, 20.0, helper.spawnWithNoFreeWill(EntityType.SQUID, POS).getMaxHealth(), "squid health");
        near(helper, 0.25, helper.spawnWithNoFreeWill(EntityType.CREEPER, POS).getAttributeValue(Attributes.MOVEMENT_SPEED), "creeper speed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jungleSpiderSpawnsInJungleViaBiomeModifier(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(ForgeRegistries.Keys.BIOME_MODIFIERS);
        helper.assertTrue(registry.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, "jungle_spider")), "biome modifier btcf:jungle_spider loaded");
        helper.succeed();
    }

    // ---------------------------------------------------------------- animal hunger

    @GameTest(template = "empty")
    public static void hungryAnimalSlowsDownAndLevelsUp(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        HungerCap cap = AnimalEvents.cap(cow).orElse(null);
        helper.assertTrue(cap != null, "cow has the hunger capability");
        cap.hunger.load(0, 3, AnimalHunger.HEALING_PERIOD);
        cap.initialized = true;
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(cap.hunger.level() == 1, "cow became famished, level " + cap.hunger.level());
            double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
            helper.assertTrue(speed < 0.2 * 0.8, "famished cow is slower, speed " + speed);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void looseFoodFeedsAHungryAnimal(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        HungerCap cap = AnimalEvents.cap(cow).orElseThrow();
        cap.hunger.load(1, 20000, AnimalHunger.HEALING_PERIOD);
        cap.initialized = true;
        helper.spawnItem(Items.WHEAT, 0.5F, 1.0F, 0.5F);
        helper.succeedWhen(() -> helper.assertTrue(cap.hunger.level() == 0, "cow ate the wheat, level " + cap.hunger.level()));
    }

    @GameTest(template = "empty")
    public static void starvingAnimalTakesDamage(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        HungerCap cap = AnimalEvents.cap(cow).orElseThrow();
        cap.hunger.load(2, 2, AnimalHunger.HEALING_PERIOD);
        cap.initialized = true;
        float before = cow.getHealth();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(cow.getHealth() < before, "starving cow lost health: " + before + " -> " + cow.getHealth());
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- drops

    @GameTest(template = "empty")
    public static void fedCowDropsBeefAndNoLeather(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        cow.kill();
        helper.runAfterDelay(2, () -> {
            helper.assertItemEntityPresent(Items.BEEF, POS, 3.0);
            helper.assertItemEntityNotPresent(Items.LEATHER, POS, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void starvingCowDropsNoMeat(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        AnimalEvents.cap(cow).orElseThrow().hunger.load(2, 20000, AnimalHunger.HEALING_PERIOD);
        AnimalEvents.cap(cow).orElseThrow().initialized = true;
        cow.kill();
        helper.runAfterDelay(2, () -> {
            helper.assertItemEntityNotPresent(Items.BEEF, POS, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void dropFormulasFollowTheRules(GameTestHelper helper) {
        MobDropManager.Rule cow = MobDropManager.INSTANCE.rule(new ResourceLocation("minecraft:cow"));
        // rng always 0: beef = 1 + 0 + 0 = 1, halved when famished = 0, starving 0
        helper.assertTrue(count(AnimalEvents.roll(cow, b -> 0, 0, 0, false, false), Items.BEEF) == 1, "fed cow, rng 0: 1 beef");
        // rng always max: beef = 1 + 2 + 0 = 3 (looting 0)
        helper.assertTrue(count(AnimalEvents.roll(cow, b -> b - 1, 0, 0, false, false), Items.BEEF) == 3, "fed cow, rng max: 3 beef");
        helper.assertTrue(count(AnimalEvents.roll(cow, b -> b - 1, 0, 1, false, false), Items.BEEF) == 1, "famished halves 3 beef to 1");
        helper.assertTrue(count(AnimalEvents.roll(cow, b -> b - 1, 0, 2, false, false), Items.BEEF) == 0, "starving drops none");
        // burning cow without the cooked-meat parameter drops burned meat (BTW item, only when registered) and no raw or cooked beef
        helper.assertTrue(count(AnimalEvents.roll(cow, b -> b - 1, 0, 0, true, false), Items.BEEF) == 0, "burning cow: no raw beef");
        MobDropManager.Rule spider = MobDropManager.INSTANCE.rule(new ResourceLocation("minecraft:spider"));
        helper.assertTrue(count(AnimalEvents.roll(spider, b -> 0, 0, 0, false, true), Items.SPIDER_EYE) == 1, "spider eye on a 0 roll");
        helper.assertTrue(count(AnimalEvents.roll(spider, b -> 5, 0, 0, false, true), Items.SPIDER_EYE) == 0, "no spider eye on roll 5 without looting");
        helper.assertTrue(count(AnimalEvents.roll(spider, b -> 5, 3, 0, false, true), Items.SPIDER_EYE) == 1, "spider eye on roll 5 with looting 3 (5 - 6 <= 0)");
        helper.succeed();
    }

    private static int count(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    // ---------------------------------------------------------------- wolf infection

    @GameTest(template = "empty", batch = "wolfInfection")
    public static void wolfThatEatsRottenFleshBecomesADireWolf(GameTestHelper helper) {
        ParityWorldGameTests.removeLeftoverPlayers(helper);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, POS);
        wolf.setInvulnerable(true);   // starving wolves take starve damage and could die before the infection ends
        HungerCap cap = AnimalEvents.cap(wolf).orElseThrow();
        cap.hunger.load(2, 20000, AnimalHunger.HEALING_PERIOD); // a wolf only picks rotten flesh off the ground when starving
        cap.initialized = true;
        helper.spawnItem(Items.ROTTEN_FLESH, 0.5F, 1.0F, 0.5F);
        // the wolf eats the loose rotten flesh: infection countdown 12000 to 23999 ticks
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(cap.infection >= AnimalEvents.INFECTION_MIN_TICKS - 40 && cap.infection < 24000,
                    "infection started, countdown " + cap.infection);
            cap.infection = 3; // do not wait 12000 ticks
        });
        helper.runAfterDelay(40, () -> {
            if (helper.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.mob.DireWolf.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(POS)).inflate(12)).isEmpty()) {
                helper.fail("no dire wolf near the arena: wolf alive=" + wolf.isAlive() + " health=" + wolf.getHealth() + " infection=" + cap.infection);
            }
            helper.assertEntityPresent(BtcfMobs.DIRE_WOLF.get());
            helper.assertTrue(!wolf.isAlive(), "the wolf is gone");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- villagers

    @GameTest(template = "empty")
    public static void vanillaVillagersBecomeBtcfVillagers(GameTestHelper helper) {
        helper.spawn(EntityType.VILLAGER, POS);
        helper.succeedWhen(() -> helper.assertEntityPresent(BtcfVillagers.VILLAGER.get()));
    }

    @GameTest(template = "empty")
    public static void everyProfessionOffersLegalTrades(GameTestHelper helper) {
        for (String name : BtcfVillagers.PROFESSIONS) {
            BtcfVillager v = helper.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), POS);
            v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get(name).get()).setLevel(1));
            var offers = v.getOffers();
            helper.assertTrue(!offers.isEmpty() && offers.size() <= 8, name + " offers " + offers.size() + " trades");
            helper.assertTrue(v.tradeIds().size() == offers.size(), name + ": every offer has a trade id");
            for (MerchantOffer o : offers) {
                helper.assertTrue(!o.getResult().isEmpty() && !o.getBaseCostA().isEmpty(), name + ": offer has input and output");
            }
        }
        helper.succeed();
    }

    private static TradeData.Profession testProfession() {
        String json = """
                {"profession":"farmer","caste":"peasant","trades":[
                 {"id":"up1","level":1,"weight":1.0,"mandatory":false,"default":true,"level_up":true,"mode":"villager_buys",
                  "input":{"item":"minecraft:cactus","min":2,"max":2},"output":{"item":"minecraft:emerald","min":1,"max":1}},
                 {"id":"a1","level":1,"weight":1.0,"mandatory":false,"default":false,"level_up":false,"mode":"villager_buys",
                  "input":{"item":"minecraft:sugar","min":4,"max":4},"output":{"item":"minecraft:emerald","min":1,"max":1}},
                 {"id":"up2","level":2,"weight":1.0,"mandatory":false,"default":false,"level_up":true,"mode":"villager_buys",
                  "input":{"item":"minecraft:egg","min":8,"max":8},"output":{"item":"minecraft:emerald","min":2,"max":2}},
                 {"id":"m2","level":2,"weight":1.0,"mandatory":true,"default":false,"level_up":false,"mode":"villager_sells",
                  "input":{"item":"minecraft:emerald","min":1,"max":1},"output":{"item":"minecraft:bread","min":4,"max":4}},
                 {"id":"v2","level":2,"weight":1.0,"mandatory":false,"default":false,"level_up":false,"mode":"variants","variants":[
                   {"id":"v2a","level":2,"weight":1.0,"mandatory":false,"level_up":false,"mode":"villager_buys",
                    "input":{"item":"minecraft:apple","min":3,"max":3},"output":{"item":"minecraft:emerald","min":1,"max":1}}]}
                ]}""";
        return TradeData.parseProfession(JsonParser.parseString(json).getAsJsonObject());
    }

    @GameTest(template = "empty")
    public static void villagerLevelsUpThroughTheLevelUpTrade(GameTestHelper helper) {
        BtcfVillager v = helper.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), POS);
        v.setTradeDataForTest(testProfession());
        v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("farmer").get()).setLevel(1));
        var offers = v.getOffers();
        helper.assertTrue(v.tradeIds().contains("up1"), "level 1 offers its level-up trade: " + v.tradeIds());
        helper.assertTrue(offers.size() == 1, "level 1 villager with one trade at its level has 1 offer: " + v.tradeIds());
        MerchantOffer up1 = offers.get(v.tradeIds().indexOf("up1"));
        // using the level-up trade with experience below 5 gives experience but no level
        v.notifyTrade(up1);
        helper.assertTrue(v.getVillagerXp() == 1, "one normal trade gives 1 xp, got " + v.getVillagerXp());
        v.setVillagerXp(5); // full for level 1
        v.notifyTrade(up1);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(v.getVillagerData().getLevel() == 2, "villager reached level 2, is " + v.getVillagerData().getLevel());
            helper.assertTrue(v.getVillagerXp() == 0, "experience reset, is " + v.getVillagerXp());
            helper.assertTrue(v.tradeIds().contains("up2") && v.tradeIds().contains("m2"), "level 2 adds level-up and mandatory trade: " + v.tradeIds());
            helper.assertTrue(v.getOffers().size() == 3, "2 levels + 1 mandatory = 3 offers (capped at 8), got " + v.getOffers().size());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void mandatoryTradesGiveNoExperience(GameTestHelper helper) {
        BtcfVillager v = helper.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), POS);
        v.setTradeDataForTest(testProfession());
        v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("farmer").get()).setLevel(2));
        var offers = v.getOffers();
        MerchantOffer m2 = offers.get(v.tradeIds().indexOf("m2"));
        v.notifyTrade(m2);
        helper.assertTrue(v.getVillagerXp() == 0, "mandatory trade gives no xp, got " + v.getVillagerXp());
        MerchantOffer up2 = offers.get(v.tradeIds().indexOf("up2"));
        v.notifyTrade(up2);
        helper.assertTrue(v.getVillagerXp() == 1, "normal trade gives 1 xp, got " + v.getVillagerXp());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void villagerKeepsTradesAcrossSaveAndLoad(GameTestHelper helper) {
        BtcfVillager v = helper.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), POS);
        v.setTradeDataForTest(testProfession());
        v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("farmer").get()).setLevel(2));
        v.getOffers();
        var tag = v.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        BtcfVillager copy = BtcfVillagers.VILLAGER.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.tradeIds().equals(v.tradeIds()), "trade ids survive: " + copy.tradeIds() + " vs " + v.tradeIds());
        helper.assertTrue(copy.getOffers().size() == v.getOffers().size(), "offers survive");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unemployedAdultVillagerGetsAProfession(GameTestHelper helper) {
        BtcfVillager v = helper.spawn(BtcfVillagers.VILLAGER.get(), POS);
        helper.succeedWhen(() -> helper.assertTrue(BtcfVillagers.nameOf(v.getVillagerData().getProfession()) != null,
                "villager took one of the five BTW professions"));
    }
}
