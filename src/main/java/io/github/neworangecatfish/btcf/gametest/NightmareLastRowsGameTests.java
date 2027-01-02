package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.CancerRules;
import io.github.neworangecatfish.btcf.core.nightmare.CancerTerrain;
import io.github.neworangecatfish.btcf.nightmare.CancerMode;
import io.github.neworangecatfish.btcf.nightmare.CancerSession;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipes;
import io.github.neworangecatfish.btcf.nightmare.NightmareSquids;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs;
import io.github.neworangecatfish.btcf.villager.TradeData;
import io.github.neworangecatfish.btcf.villager.TradeManager;
import io.github.neworangecatfish.btcf.worldgen.CancerLavaOceanFeature;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The last Nightmare Mode rows: needle trade and melting, the Merchant's level 5 trades, parts of Cancer Mode. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareLastRowsGameTests {
    @GameTest(template = "empty", batch = "lastRowsNeedles")
    public static void needlesMeltAndTheLibrarianBuysThem(GameTestHelper h) {
        List<ItemStack> in = List.of(new ItemStack(NightmareItems.KNITTING_NEEDLES.get()));
        var match = NightmareRecipes.find(in);
        h.assertTrue(match.isPresent(), "needles have a Nightmare crucible recipe");
        List<ItemStack> out = match.get().outputs();
        h.assertTrue(out.size() == 1 && out.get(0).is(Items.IRON_NUGGET) && out.get(0).getCount() == 2, "2 iron nuggets, got " + out);

        TradeData.Profession librarian = TradeManager.INSTANCE.profession("librarian");
        h.assertTrue(librarian.playablePool(true).stream().anyMatch(e -> e.id().equals("nm_buy_knitting_needles") && e.level() == 1),
                "with Nightmare the librarian may buy needles at level 1");
        h.assertTrue(librarian.playablePool(false).stream().noneMatch(e -> e.id().startsWith("nm_")), "not without Nightmare");
        TradeData.Trade t = librarian.leaf("nm_buy_knitting_needles");
        h.assertTrue(t.playable() && t.input().min() == 1 && t.output().min() == 2 && t.output().max() == 3, "1 needles for 2 to 3 emeralds");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsMerchant")
    public static void merchantHasTheLevelFiveTrades(GameTestHelper h) {
        TradeData.Profession merchant = TradeManager.INSTANCE.profession("merchant");
        for (String id : new String[] {"level_5_goods", "level_5_nm_time_bottle", "level_5_world", "level_5_relics"}) {
            h.assertTrue(merchant.playablePool().stream().anyMatch(e -> e.id().equals(id) && e.level() == 5 && e.mandatory()),
                    "a mandatory level 5 trade " + id);
            h.assertTrue(merchant.top(id).playableLeaves().size() == merchant.top(id).leafCount(), "every item of " + id + " exists");
        }
        h.assertTrue(merchant.leaf("scroll_power") != null && merchant.leaf("scroll_power").playable(), "the Merchant trades scrolls");
        var potion = merchant.leaf("healing_potion");
        h.assertTrue(potion != null && potion.playable() && "minecraft:strong_healing".equals(potion.input().potion()),
                "the Merchant buys Potions of Healing II");
        h.assertTrue("minecraft:ink_sac".equals(merchant.leaf("black_dye").input().item()), "and ink sacs, the old black dye");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsWither")
    public static void cancerWitherThinksOnlyWithAPlayerClose(GameTestHelper h) {
        // never added to the level: it does not count as the world's first Wither
        WitherBoss w = new WitherBoss(EntityType.WITHER, h.getLevel());
        CancerMode.witherAi(w, true, false);
        h.assertTrue(w.isNoAi(), "nobody within 6 blocks: no AI");
        CancerMode.witherAi(w, true, true);
        h.assertTrue(!w.isNoAi(), "a player within 6 blocks: AI back");
        CancerMode.witherAi(w, true, false);
        CancerMode.witherAi(w, false, false);
        h.assertTrue(!w.isNoAi(), "Cancer Mode off: AI back");
        h.assertTrue(!CancerRules.witherCountsAsSummoned(true, false) && CancerRules.witherCountsAsSummoned(true, true)
                && CancerRules.witherCountsAsSummoned(false, false), "a pre-hardmode Wither does not start the endgame in Cancer Mode");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsBloodWither")
    public static void cancerLeavesTheBloodWitherAlone(GameTestHelper h) {
        // never added to the level, so it starts no fight
        BloodWither blood = BloodWitherMobs.BLOOD_WITHER.get().create(h.getLevel());
        blood.setPos(h.absoluteVec(new Vec3(1.0, 1.0, 1.0)));
        CancerMode.witherAi(blood, true, false);
        h.assertTrue(!blood.isNoAi(), "the Blood Wither keeps its AI with nobody near");
        try {
            NightmareToggles.forceModes(null, true, null);
            blood.tickCount = CancerRules.WITHER_DESPAWN_TICKS;
            CancerMode.onWitherTick(new LivingEvent.LivingTickEvent(blood));
        } finally {
            NightmareToggles.forceModes(null, null, null);
        }
        h.assertTrue(!blood.isRemoved() && !blood.isNoAi(), "Cancer Mode does not switch off or remove the Blood Wither");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsLava")
    public static void cancerOceansHoldSomeLava(GameTestHelper h) {
        // an 8 by 8 column of water, 3 deep, in stone so that nothing flows
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                for (int y = 1; y <= 4; y++) {
                    boolean inside = x > 0 && x < 9 && z > 0 && z < 9 && y > 1;
                    h.setBlock(new BlockPos(x, y, z), inside ? Blocks.WATER : Blocks.STONE);
                }
            }
        }
        BlockPos top = h.absolutePos(new BlockPos(1, 4, 1));
        int made = CancerLavaOceanFeature.flood(h.getLevel(), new BlockPos(top.getX(), 0, top.getZ()), 8, top.getY(), RandomSource.create(1));
        int lava = 0;
        for (int x = 1; x <= 8; x++) {
            for (int z = 1; z <= 8; z++) {
                for (int y = 2; y <= 4; y++) {
                    // in a loaded world the new lava turns to obsidian at once, where it touches water
                    var now = h.getBlockState(new BlockPos(x, y, z));
                    if (now.is(Blocks.LAVA) || now.is(Blocks.OBSIDIAN)) {
                        lava++;
                    }
                }
            }
        }
        boolean fine = made == lava && lava > 8 && lava < 48; // 192 water blocks, one in eight expected
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                for (int y = 4; y >= 1; y--) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        h.assertTrue(fine, "about one block in eight is lava, got " + lava + " (made " + made + ")");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsFood")
    public static void bottleOfTimeAndStew(GameTestHelper h) {
        ItemStack bottle = new ItemStack(NightmareItems.TIME_BOTTLE.get());
        h.assertTrue(bottle.getUseDuration() == 128, "drunk four times slower than food");
        var stew = NightmareItems.CREEPER_STEW.get().getFoodProperties();
        h.assertTrue(stew.getNutrition() == 6 && stew.getEffects().size() == 1
                && stew.getEffects().get(0).getFirst().getDuration() == 200
                && stew.getEffects().get(0).getFirst().getAmplifier() == 4, "stew: 6 half shanks, Regeneration V for 10 seconds");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsTerrain")
    public static void cancerModeCorruptsTheTerrainNoise(GameTestHelper h) {
        BlendedNoise noise = BlendedNoise.createUnseeded(0.25, 0.125, 80.0, 160.0, 8.0);
        boolean changed = false;
        boolean left = true;
        try {
            for (int i = 0; i < 40; i++) {
                DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(i * 16 + 3, 40 + i, i * 7);
                NightmareToggles.forceModes(null, false, null);
                double plain = noise.compute(at);
                NightmareToggles.forceModes(null, true, null);
                double corrupted = noise.compute(at);
                changed |= corrupted != plain;
                left &= corrupted == CancerTerrain.at(plain, at.blockX(), at.blockY(), at.blockZ(), false);
            }
        } finally {
            NightmareToggles.forceModes(null, null, null);
        }
        h.assertTrue(changed, "the noise differs in Cancer Mode");
        h.assertTrue(left, "and by exactly the source's rules");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lastRowsButtons")
    public static void buffSquidsButtonCountsInCancerModeOnly(GameTestHelper h) {
        try {
            CancerSession.setSquidBuffs(2);
            NightmareToggles.forceModes(null, false, null);
            double off = NightmareSquids.bonus();
            NightmareToggles.forceModes(null, true, null);
            double on = NightmareSquids.bonus();
            h.assertTrue(Math.abs(on - off * 1.026) < 1e-9, "two presses add 0.026, got " + off + " and " + on);
        } finally {
            CancerSession.setSquidBuffs(0);
            NightmareToggles.forceModes(null, null, null);
        }
        h.succeed();
    }
}
