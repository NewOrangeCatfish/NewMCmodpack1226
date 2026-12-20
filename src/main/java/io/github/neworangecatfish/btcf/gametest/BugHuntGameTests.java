package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import io.github.neworangecatfish.btcf.heat.recipe.GridRecipe;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import io.github.neworangecatfish.btcf.mob.squid.SquidHuntGoal;
import io.github.neworangecatfish.btcf.player.BtcfFoodData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.player.PlayerRules;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Regression tests for the bugs a source-reading sweep of `dev` found (headless tests missed them). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHuntGameTests {
    private static final String BATCH = "bughunt";

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-bug"));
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

    // ---- player data survives a respawn / the End exit ----

    @GameTest(template = "empty", batch = BATCH)
    public static void playerDataIsCopiedOnCloneAfterTheOldPlayerWasRemoved(GameTestHelper h) {
        ServerPlayer old = survivalPlayer(h);
        ServerPlayer fresh = survivalPlayer(h);
        BtcfPlayerData od = BtcfPlayerData.get(old);
        od.lastAssignTime = 777;
        od.hasSpawn = true;
        od.spawnX = 5;
        old.invalidateCaps();   // Entity.remove does this before PlayerEvent.Clone fires
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(fresh, old, true));
        BtcfPlayerData nd = BtcfPlayerData.get(fresh);
        h.assertTrue(nd != null && nd.lastAssignTime == 777 && nd.hasSpawn && nd.spawnX == 5,
                "spawn bookkeeping was copied, got lastAssignTime " + (nd == null ? "no data" : nd.lastAssignTime));
        finish(h, old, fresh);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void foodDataCarriedOverByRestoreFromIsRebound(GameTestHelper h) throws ReflectiveOperationException {
        ServerPlayer a = survivalPlayer(h);
        ServerPlayer b = survivalPlayer(h);
        var field = ObfuscationReflectionHelper.findField(Player.class, "f_36097_");   // foodData
        field.set(b, a.getFoodData());   // ServerPlayer.restoreFrom(keepEverything) copies the FoodData object
        PlayerRules.installFoodData(b);
        BtcfPlayerData d = BtcfPlayerData.get(b);
        h.assertTrue(b.getFoodData() instanceof BtcfFoodData bf && bf.model() == d.hunger, "food data is bound to the new player's data");
        finish(h, a, b);
    }

    // ---- mobs ----

    @GameTest(template = "empty", batch = BATCH)
    public static void squidHuntGoalToleratesAClearedTarget(GameTestHelper h) {
        var squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 2, 2));
        new SquidHuntGoal(squid).tick();   // used to throw an NPE when SquidEvents had cleared the target
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void jungleSpiderUsesAPlacementThatAllowsLeaves(GameTestHelper h) {
        var type = io.github.neworangecatfish.btcf.mob.BtcfMobs.JUNGLE_SPIDER.get();
        h.assertTrue(net.minecraft.world.entity.SpawnPlacements.getPlacementType(type) == net.minecraft.world.entity.SpawnPlacements.Type.NO_RESTRICTIONS,
                "ON_GROUND would reject leaves because leaves are not valid spawn blocks for spiders");
        // free cells over leaves: the rule itself accepts (height permitting)
        BlockPos leaf = new BlockPos(2, 1, 2);
        h.setBlock(leaf, Blocks.OAK_LEAVES);
        ServerLevel level = h.getLevel();
        BlockPos above = h.absolutePos(leaf.above());
        h.assertTrue(level.getBlockState(above).isAir(), "cell above the leaves is free");
        if (level.getDifficulty() != Difficulty.PEACEFUL && above.getY() > level.getSeaLevel() - 5) {
            h.assertTrue(JungleSpider.checkSpawnRules(type, level, net.minecraft.world.entity.MobSpawnType.NATURAL, above, level.random),
                    "spawn rule accepts a free cell on leaves");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void btwVillagerKeepsItsProfessionAndOffersWhileItsBrainRuns(GameTestHelper h) {
        BtcfVillager v = h.spawn(BtcfVillagers.VILLAGER.get(), new BlockPos(2, 1, 2));
        var farmer = BtcfVillagers.PROFESSION.get("farmer").get();
        v.setVillagerData(v.getVillagerData().setProfession(farmer).setLevel(1));
        var offers = v.getOffers();
        h.runAfterDelay(60, () -> {
            h.assertTrue(v.getVillagerData().getProfession() == farmer, "profession stays farmer, is " + v.getVillagerData().getProfession());
            h.assertTrue(v.getOffers() == offers, "offers were not rerolled");
            h.succeed();
        });
    }

    // ---- heat machines ----

    @GameTest(template = "arena", batch = BATCH)
    public static void mortaringALooseOvenDropsNothing(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos.below(), Blocks.STONE);
        h.setBlock(pos, HeatRegistry.LOOSE_OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        be.setItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF, 3));
        ((OvenBlock) h.getBlockState(pos).getBlock()).applyMortar(h.getLevel(), h.absolutePos(pos));
        OvenBlockEntity after = (OvenBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(after.getItem(OvenBlockEntity.INPUT).getCount() == 3, "contents kept in the oven");
        h.runAfterDelay(2, () -> {
            // only beef counts: items dropped by tests running next to this arena are not copies of the oven's contents
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(6), e -> e.getItem().is(Items.BEEF));
            h.assertTrue(drops.isEmpty(), "no copy of the contents on the ground: " + drops.size());
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void hoppersCanOnlyFillInputAndFuelAndTakeOutputOfAnOven(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(be.canPlaceItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF)), "input takes food");
        h.assertFalse(be.canPlaceItem(OvenBlockEntity.OUTPUT, new ItemStack(Items.BEEF)), "output takes nothing from a hopper");
        h.assertFalse(be.canPlaceItem(OvenBlockEntity.FUEL, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "wicker_pane")))), "fuel slot refuses the half made wicker piece");
        h.assertTrue(be.canTakeItem(be, OvenBlockEntity.OUTPUT, new ItemStack(Items.BEEF)), "output can be taken");
        h.assertFalse(be.canTakeItem(be, OvenBlockEntity.INPUT, new ItemStack(Items.BEEF)), "input cannot be taken");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bughunt_soulforge")
    public static void soulforgeResultTakesExactlyOneItemPerCell(GameTestHelper h) {
        Ingredient iron = Ingredient.of(Items.IRON_INGOT);
        GridRecipe recipe = new GridRecipe(2, 2, List.of(iron, iron, iron, Ingredient.EMPTY), new ItemStack(Items.ANVIL));
        HeatRecipes.SOULFORGE.add(recipe);
        try {
            Player player = h.makeMockPlayer();
            SoulforgeMenu menu = new SoulforgeMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
            menu.grid().setItem(5, new ItemStack(Items.IRON_INGOT, 2));
            menu.grid().setItem(6, new ItemStack(Items.IRON_INGOT, 64));
            menu.grid().setItem(9, new ItemStack(Items.IRON_INGOT, 1));
            h.assertTrue(menu.resultContainer().getItem(0).is(Items.ANVIL), "recipe matches");
            ItemStack out = menu.getSlot(0).getItem().copy();
            menu.getSlot(0).onTake(player, out);
            h.assertTrue(menu.grid().getItem(5).getCount() == 1, "cell of 2 is left with 1, has " + menu.grid().getItem(5).getCount());
            h.assertTrue(menu.grid().getItem(6).getCount() == 63, "cell of 64 is left with 63, has " + menu.grid().getItem(6).getCount());
            h.assertTrue(menu.grid().getItem(9).isEmpty(), "cell of 1 is empty");
        } finally {
            HeatRecipes.SOULFORGE.remove(recipe);
        }
        h.succeed();
    }

    // ---- items ----

    @GameTest(template = "empty", batch = BATCH)
    public static void aShotBroadheadArrowIsPickedUpAsABroadheadArrow(GameTestHelper h) throws ReflectiveOperationException {
        ServerPlayer p = survivalPlayer(h);
        Item broadhead = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "broadhead_arrow"));
        Arrow arrow = (Arrow) ((net.minecraft.world.item.ArrowItem) broadhead).createArrow(h.getLevel(), new ItemStack(broadhead), p);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        var inGround = ObfuscationReflectionHelper.findField(AbstractArrow.class, "f_36703_");
        inGround.set(arrow, true);
        var shake = ObfuscationReflectionHelper.findField(AbstractArrow.class, "f_36706_");
        shake.set(arrow, 0);
        arrow.playerTouch(p);
        h.assertTrue(p.getInventory().countItem(broadhead) == 1 && p.getInventory().countItem(Items.ARROW) == 0,
                "inventory holds a broadhead arrow, not a plain one");
        finish(h, p);
    }

    // ---- data ----

    @GameTest(template = "empty", batch = BATCH)
    public static void advancementTagsHaveMembersAndTheBeaconDrops(GameTestHelper h) {
        for (String t : new String[] {"armor/wool", "armor/steel", "bricks/stone"}) {
            TagKey<Item> tag = TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, t));
            boolean any = ForgeRegistries.ITEMS.getValues().stream().anyMatch(i -> new ItemStack(i).is(tag));
            h.assertTrue(any, "item tag btcf:" + t + " has members");
        }
        var table = h.getLevel().getServer().getLootData().getLootTable(ForgeRegistries.BLOCKS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "beacon")).getLootTable());
        h.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "beacon has a loot table");
        h.succeed();
    }

    // ---- batch 2 ----

    @GameTest(template = "empty", batch = BATCH)
    public static void adventureAndSpectatorPlayersMayNotUseItemsOnBlocks(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BlockPos pos = h.absolutePos(new BlockPos(2, 1, 2));
        ItemStack stack = new ItemStack(Items.POTATO);
        h.assertTrue(io.github.neworangecatfish.btcf.misc.BuildPermission.mayUse(p, pos, net.minecraft.core.Direction.UP, stack), "survival may");
        p.setGameMode(GameType.ADVENTURE);
        h.assertFalse(io.github.neworangecatfish.btcf.misc.BuildPermission.mayUse(p, pos, net.minecraft.core.Direction.UP, stack), "adventure may not");
        p.setGameMode(GameType.SPECTATOR);
        h.assertFalse(io.github.neworangecatfish.btcf.misc.BuildPermission.mayUse(p, pos, net.minecraft.core.Direction.UP, stack), "spectator may not");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void litDynamiteSendsItsFuseToTheClient(GameTestHelper h) {
        var d = new io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity(h.getLevel(), h.absoluteVec(new Vec3(2.5, 3, 2.5)).x,
                h.absoluteVec(new Vec3(2.5, 3, 2.5)).y, h.absoluteVec(new Vec3(2.5, 3, 2.5)).z);
        d.light();
        h.getLevel().addFreshEntity(d);
        h.runAfterDelay(5, () -> {
            h.assertTrue(d.isLit() && d.syncedFuse() == d.fuse() && d.fuse() < 100, "synced fuse " + d.syncedFuse() + " matches " + d.fuse());
            d.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void knitWoolFollowsBtwDyeOrder(GameTestHelper h) {
        // BTW numbers wool pieces and knit wool in dye order (0 black ... 15 white): the loom turns knit 0 into carpet 15 (black)
        Item knit = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "black_knit_wool"));
        var found = io.github.neworangecatfish.btcf.recipe.BtcfRecipes.findBulk(h.getLevel(), io.github.neworangecatfish.btcf.recipe.BulkSystem.LOOM,
                List.of(new ItemStack(knit, 2)));
        boolean ok = found.isPresent() && found.get().outputs().stream().anyMatch(o -> o.is(Items.BLACK_CARPET));
        h.assertTrue(ok, "black knit wool looms into a black carpet");
        h.succeed();
    }
}
