package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.expect;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.unlock;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import io.github.neworangecatfish.btcf.endgame.beacon.RespawnBeacons;
import io.github.neworangecatfish.btcf.endgame.enchant.ArcaneScrollItem;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Achievements earned the way a player earns them: a real player does the thing (hits, uses an item, puts armour on,
 * changes dimension, trades, clicks the enchanter, respawns) and the advancement has to arrive by itself.
 * Every test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AchievementPathGameTests {
    private static final BlockPos STAND = new BlockPos(2, 2, 2);

    private static Item item(String id) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (i == null || i == Items.AIR) throw new net.minecraft.gametest.framework.GameTestAssertException("no item " + id);
        return i;
    }

    @GameTest(template = "empty", batch = "ach_skeleton_club")
    public static void achievementClubbingASkeleton(GameTestHelper h) {
        String id = "btcf:getting_started/killed_skeleton_with_club";
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        Skeleton bare = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 2, 1));
        bare.hurt(h.getLevel().damageSources().playerAttack(p), 100.0F);
        h.assertTrue(bare.isDeadOrDying(), "the first skeleton died");
        h.assertTrue(!PathPlayers.done(p, id), "an empty hand does not count");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("btcf:bone_club")));
        Skeleton clubbed = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 2, 3));
        clubbed.hurt(h.getLevel().damageSources().playerAttack(p), 100.0F);
        expect(h, p, id);
        succeed(h, p);
    }

    /** Holds use on a half-made item with one step left, the way the client would. */
    private static void finishWork(GameTestHelper h, ServerPlayer p, ItemStack stack) {
        stack.setDamageValue(1);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        for (int i = 0; i < 12; i++) p.doTick();
    }

    @GameTest(template = "empty", batch = "ach_fish_hook")
    public static void achievementCarvingABoneIntoAHook(GameTestHelper h) {
        String id = "btcf:getting_started/craft_bone_hook";
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        finishWork(h, p, new ItemStack(item("btcf:bone_carving")));
        h.assertTrue(p.getMainHandItem().is(item("btcf:bone_fish_hook")), "the carving became a hook, got " + p.getMainHandItem());
        expect(h, p, id);
        succeed(h, p);
    }

    @GameTest(template = "empty", batch = "ach_knitting")
    public static void achievementFinishingKnitting(GameTestHelper h) {
        String id = "btcf:getting_started/craft_wool_knit";
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        finishWork(h, p, new ItemStack(item("btcf:knitting")));
        h.assertTrue(p.getMainHandItem().is(item("btcf:knitting_needles")), "the needles stay in the hand, got " + p.getMainHandItem());
        expect(h, p, id);
        succeed(h, p);
    }

    private static void wear(GameTestHelper h, String id, String armour) {
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        p.doTick();
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item(armour)));
        p.doTick();
        expect(h, p, id);
        succeed(h, p);
    }

    @GameTest(template = "empty", batch = "ach_wool_armor")
    public static void achievementPuttingOnWool(GameTestHelper h) {
        wear(h, "btcf:getting_started/equip_wool_armor", "btcf:wool_helmet");
    }

    @GameTest(template = "empty", batch = "ach_iron_armor")
    public static void achievementPuttingOnIron(GameTestHelper h) {
        wear(h, "btcf:iron_age/equip_iron_armor", "minecraft:iron_helmet");
    }

    @GameTest(template = "empty", batch = "ach_diamond_armor")
    public static void achievementPuttingOnDiamond(GameTestHelper h) {
        wear(h, "btcf:iron_age/equip_diamond_armor", "minecraft:diamond_helmet");
    }

    @GameTest(template = "empty", batch = "ach_steel_armor")
    public static void achievementPuttingOnSteel(GameTestHelper h) {
        wear(h, "btcf:end_game/equip_steel_armor", "btcf:plate_helmet");
    }

    /** What a portal does once its timer runs out. Vanilla needs to know which portal block was entered. */
    private static void changeDimension(ServerPlayer p, ServerLevel to) {
        p.handleInsidePortal(p.blockPosition());
        p.changeDimension(to);
    }

    private static void travel(GameTestHelper h, net.minecraft.resources.ResourceKey<Level> to, String... ids) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            ServerPlayer p = join(h, STAND);
            for (String id : ids) unlock(h, p, id);
            ServerLevel target = p.server.getLevel(to);
            h.assertTrue(target != null, "the server has " + to.location());
            changeDimension(p, target);
            h.assertTrue(p.level().dimension() == to, "the player is in " + to.location());
            for (String id : ids) expect(h, p, id);
            succeed(h, p);
        } finally {
            restore.run();
        }
    }

    @GameTest(template = "empty", batch = "ach_nether", timeoutTicks = 200)
    public static void achievementEnteringTheNether(GameTestHelper h) {
        travel(h, Level.NETHER, "btcf:iron_age/enter_nether");
    }

    @GameTest(template = "empty", batch = "ach_end", timeoutTicks = 200)
    public static void achievementEnteringTheEnd(GameTestHelper h) {
        travel(h, Level.END, "btcf:automation/enter_end", "btcf:end_game/enter_end_root");
    }

    @GameTest(template = "empty", batch = "ach_dragon")
    public static void achievementKillingTheDragon(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            String id = "btcf:end_game/killed_dragon";
            ServerPlayer p = join(h, STAND);
            unlock(h, p, id);
            EnderDragon dragon = h.spawnWithNoFreeWill(EntityType.ENDER_DRAGON, new BlockPos(3, 4, 3));
            dragon.hurt(dragon.head, h.getLevel().damageSources().playerAttack(p), 100000.0F);
            boolean got = PathPlayers.done(p, id);
            dragon.discard();
            h.assertTrue(got, id + " was awarded by the killing blow");
            succeed(h, p);
        } finally {
            restore.run();
        }
    }

    @GameTest(template = "empty", batch = "ach_trades")
    public static void achievementTradingWithEveryProfession(GameTestHelper h) {
        ServerPlayer p = join(h, STAND);
        PathPlayers.award(p, "btcf:automation/cure_villager");
        PathPlayers.award(p, "btcf:automation/convert_soulforge"); // the librarian's last rung also wants this
        for (String job : new String[]{"butcher", "farmer", "librarian", "priest", "blacksmith"}) {
            String first = "btcf:automation/traded_with_" + job;
            String max = "btcf:automation/max_level_" + job;
            BtcfVillager v = h.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), new BlockPos(1, 2, 1));
            v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get(job).get()).setLevel(1));
            v.setTradingPlayer(p);
            h.assertTrue(!PathPlayers.done(p, first), first + " is not done before the trade");
            MerchantOffer offer = new MerchantOffer(new ItemStack(Items.EMERALD), new ItemStack(Items.BREAD), 4, 0, 0.0F);
            v.notifyTrade(offer); // what the trade screen's result slot calls
            expect(h, p, first);
            h.assertTrue(!PathPlayers.done(p, max), "a level 1 trade does not finish " + max);
            v.setVillagerData(v.getVillagerData().setLevel(5));
            v.notifyTrade(offer);
            expect(h, p, max);
            v.discard();
        }
        succeed(h, p);
    }

    /** BTW's way: a soul urn on a zombie villager, with no weakness or golden apple. */
    @GameTest(template = "empty", batch = "ach_cure_urn", timeoutTicks = 100)
    public static void achievementSoulUrnCuresAZombieVillager(GameTestHelper h) {
        String id = "btcf:automation/cure_villager";
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        ZombieVillager zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE_VILLAGER, new BlockPos(3, 2, 3));
        var urn = new io.github.neworangecatfish.btcf.endgame.soul.UrnEntity(h.getLevel(), p);
        urn.onHit(new net.minecraft.world.phys.EntityHitResult(zombie));
        h.assertTrue(urn.isRemoved(), "the urn is used up");
        h.assertTrue(zombie.isConverting(), "the soul urn started the cure");
        // the cure takes 3600 ticks or more; shorten what is left, keeping who started it
        var tag = new net.minecraft.nbt.CompoundTag();
        zombie.addAdditionalSaveData(tag);
        int time = tag.getInt("ConversionTime");
        h.assertTrue(time >= 3600 && time <= 6000, "BTW's cure time, got " + time);
        h.assertTrue(tag.hasUUID("ConversionPlayer") && tag.getUUID("ConversionPlayer").equals(p.getUUID()), "the thrower is remembered");
        tag.putInt("ConversionTime", 5);
        zombie.readAdditionalSaveData(tag);
        h.runAfterDelay(20, () -> {
            h.assertTrue(zombie.isRemoved(), "the zombie villager became a villager");
            expect(h, p, id);
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, zombie.getBoundingBox().inflate(3))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            succeed(h, p);
        });
    }

    @GameTest(template = "empty", batch = "ach_cure_apple", timeoutTicks = 100)
    public static void achievementGoldenAppleCureCounts(GameTestHelper h) {
        String id = "btcf:automation/cure_villager";
        ServerPlayer p = join(h, STAND);
        unlock(h, p, id);
        ZombieVillager zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE_VILLAGER, new BlockPos(3, 2, 3));
        zombie.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
        p.interactOn(zombie, InteractionHand.MAIN_HAND);
        h.assertTrue(zombie.isConverting(), "the golden apple started the cure");
        var tag = new net.minecraft.nbt.CompoundTag();
        zombie.addAdditionalSaveData(tag);
        tag.putInt("ConversionTime", 5);
        zombie.readAdditionalSaveData(tag);
        h.runAfterDelay(20, () -> {
            expect(h, p, id);
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, zombie.getBoundingBox().inflate(3))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            succeed(h, p);
        });
    }

    /** Three infused skulls on bone blocks, hit with a soul urn. */
    @GameTest(template = "arena", batch = "ach_wither")
    public static void achievementBuildingTheWither(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            String id = "btcf:automation/summon_wither";
            ServerPlayer p = join(h, new BlockPos(1, 2, 1));
            unlock(h, p, id);
            BlockPos mid = new BlockPos(3, 3, 3);
            for (int dx = -1; dx <= 1; dx++) {
                h.setBlock(mid.offset(dx, 0, 0), Blocks.BONE_BLOCK);
                h.setBlock(mid.offset(dx, 1, 0), EndgameRegistry.INFUSED_SKULL.get());
            }
            h.setBlock(mid.below(), Blocks.BONE_BLOCK);
            var urn = new io.github.neworangecatfish.btcf.endgame.soul.UrnEntity(h.getLevel(), p);
            BlockPos hit = h.absolutePos(mid.below());
            urn.onHit(new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(hit), net.minecraft.core.Direction.NORTH, hit, false));
            var withers = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.boss.wither.WitherBoss.class,
                    new net.minecraft.world.phys.AABB(hit).inflate(4));
            boolean got = PathPlayers.done(p, id);
            int count = withers.size();
            withers.forEach(net.minecraft.world.entity.Entity::discard);
            h.assertTrue(count == 1, "one wither was built, got " + count);
            h.assertTrue(got, id + " was awarded");
            succeed(h, p);
        } finally {
            restore.run();
        }
    }

    private static void bookshelves(GameTestHelper h, BlockPos centre, int count) {
        int placed = 0;
        for (int x = -6; x <= 6 && placed < count; x++) {
            for (int z = -6; z <= 6 && placed < count; z++) {
                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
                h.setBlock(centre.offset(x, 0, z), Blocks.BOOKSHELF);
                placed++;
            }
        }
    }

    private static InfernalEnchanterMenu enchanter(GameTestHelper h, ServerPlayer p, BlockPos table) {
        return new InfernalEnchanterMenu(1, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(table)));
    }

    /** Scroll Apprentice on any enchant; Scroll Master only for BTW's 120 levels, a steel item's fourth enchantment. */
    @GameTest(template = "endgame_arena", batch = "ach_infernal")
    public static void achievementInfernalEnchanting(GameTestHelper h) {
        String first = "btcf:end_game/use_infernal_enchanter";
        String max = "btcf:end_game/max_infernal_enchant";
        BlockPos table = new BlockPos(6, 1, 6);
        h.setBlock(table, EndgameRegistry.infernalEnchanterBlock());
        bookshelves(h, table, 130);
        ServerPlayer p = join(h, new BlockPos(6, 1, 8));
        unlock(h, p, first);
        p.giveExperienceLevels(400);
        // a wooden sword's second enchantment can cost exactly 40, which is twice its limit of 20: not the achievement
        InfernalEnchanterMenu menu = enchanter(h, p, table);
        ItemStack wood = new ItemStack(Items.WOODEN_SWORD);
        wood.enchant(Enchantments.UNBREAKING, 1);
        menu.table().setItem(0, ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.MOB_LOOTING));
        menu.table().setItem(1, wood);
        h.assertTrue(menu.costOf(0) == 40, "looting on an enchanted wooden sword: 10 + 30, got " + menu.costOf(0));
        h.assertTrue(menu.clickMenuButton(p, 0), "bought");
        expect(h, p, first);
        h.assertTrue(!PathPlayers.done(p, max), "a wooden sword never reaches Scroll Master");
        menu.table().setItem(1, ItemStack.EMPTY);
        ItemStack steel = new ItemStack(BtcfItems.get("steel_sword"));
        steel.enchant(Enchantments.SHARPNESS, 1);
        steel.enchant(Enchantments.UNBREAKING, 1);
        steel.enchant(Enchantments.FIRE_ASPECT, 1);
        menu.table().setItem(0, ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.MOB_LOOTING));
        menu.table().setItem(1, steel);
        h.assertTrue(menu.costOf(2) == 120, "the dearest rung: 30 + 3 x 30, got " + menu.costOf(2));
        h.assertTrue(menu.clickMenuButton(p, 2), "400 levels and 130 bookshelves are enough");
        expect(h, p, max);
        succeed(h, p);
    }

    private static final BlockPos BEACON = new BlockPos(6, 6, 6);

    private static BtcfBeaconBlockEntity steelBeacon(GameTestHelper h, int levels) {
        for (int n = 1; n <= levels; n++) {
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) h.setBlock(BEACON.offset(x, -n, z), BtcfBlocks.get("soulforged_steel_block"));
            }
        }
        h.setBlock(BEACON, EndgameRegistry.BEACON.get());
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), h.absolutePos(BEACON), true); // the arena is under its own barrier roof
        return (BtcfBeaconBlockEntity) h.getBlockEntity(BEACON);
    }

    /** The full steel beacon, then dying in the Nether and coming back beside it. */
    @GameTest(template = "endgame_arena", batch = "ach_beacon", timeoutTicks = 400)
    public static void achievementSteelBeaconAndRespawnAcrossDimensions(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            String built = "btcf:end_game/max_steel_beacon";
            String across = "btcf:end_game/steel_beacon_respawn_across_dimensions";
            BtcfBeaconBlockEntity be = steelBeacon(h, 4);
            ServerPlayer p = join(h, new BlockPos(6, 6, 8));
            unlock(h, p, built);
            be.updatePowerState(h.getLevel());
            h.assertTrue(be.getKind() == BeaconKind.SPAWN_ANCHOR && be.getLevels() == 4, "a level 4 spawn anchor");
            expect(h, p, built);
            BlockPos beacon = h.absolutePos(BEACON);
            h.assertTrue(RespawnBeacons.tryBind(p, h.getLevel(), beacon, be, ItemStack.EMPTY), "right click binds");
            changeDimension(p, p.server.getLevel(Level.NETHER));
            p.hasChangedDimension(); // the client's acknowledgement: until then the player cannot be hurt
            PathPlayers.endSpawnProtection(p);
            h.assertTrue(!PathPlayers.done(p, across), "not done before dying");
            p.kill();
            h.assertTrue(p.isDeadOrDying(), "the player died in the Nether");
            // press "Respawn" the way the client does, then acknowledge the teleports it was sent
            var connection = p.connection;
            connection.handleClientCommand(new net.minecraft.network.protocol.game.ServerboundClientCommandPacket(
                    net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            ServerPlayer back = connection.player;
            h.assertTrue(back != p, "a new body");
            for (int i = 0; i < 64; i++) connection.handleAcceptTeleportPacket(new net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket(i));
            h.assertTrue(back.level() == h.getLevel(), "respawned in the beacon's dimension, got " + back.level().dimension().location());
            h.assertTrue(back.blockPosition().closerThan(beacon, 14.0), "beside the beacon, " + back.blockPosition() + " vs " + beacon);
            expect(h, back, across);
            BtcfBeaconBlockEntity.forceSky(h.getLevel(), beacon, null);
            succeed(h, back);
        } finally {
            restore.run();
        }
    }
}
