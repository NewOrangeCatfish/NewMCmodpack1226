package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.SoulforgedArmor;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEffects;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconLocations;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import io.github.neworangecatfish.btcf.endgame.beacon.RespawnBeacons;
import io.github.neworangecatfish.btcf.endgame.enchant.ArcaneScrollItem;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalLimits;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.RespawnResult;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.endgame.soul.SoulStructures;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlock;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import io.github.neworangecatfish.btcf.endgame.vessel.DragonXp;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * M5 End Game: beacons, respawn beacon, infernal enchanter, arcane scrolls, Vessel of the Dragon, soul urn builds.
 * Tests call the code directly (no waiting). Beacon pyramids need the 13 wide `endgame_arena` template.
 * Each beacon test uses its own effect kind, because the beacon list is shared by all tests of a world.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndgameGameTests {
    private static final String B = "endgame";

    static ServerPlayer newPlayer(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-endgame"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static final BlockPos BEACON = new BlockPos(6, 6, 6);

    /** Layers 1..levels of a pyramid of {@code base} under the beacon spot (relative coordinates), then the beacon. */
    private static BtcfBeaconBlockEntity pyramid(GameTestHelper h, Block base, int levels) {
        for (int n = 1; n <= levels; n++) {
            for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) h.setBlock(BEACON.offset(x, -n, z), base);
        }
        h.setBlock(BEACON, EndgameRegistry.BEACON.get());
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), h.absolutePos(BEACON), true); // the arena is underground
        return (BtcfBeaconBlockEntity) h.getBlockEntity(BEACON);
    }

    private static void update(GameTestHelper h, BtcfBeaconBlockEntity be) {
        be.updatePowerState(h.getLevel());
    }

    // ---------------------------------------------------------------- registry and tags

    @GameTest(template = "empty", batch = B)
    public static void endgameIdsAreRegistered(GameTestHelper h) {
        h.assertTrue(EndgameRegistry.BEACON.get() != Blocks.AIR, "beacon block");
        h.assertTrue(EndgameRegistry.FORTUNE.get() != null && EndgameRegistry.LOOTING.get() != null && EndgameRegistry.TRUE_SIGHT.get() != null, "three beacon potions");
        h.assertTrue(EndgameRegistry.infernalEnchanterBlock() instanceof io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterBlock, "enchanter block has its own class");
        h.assertTrue(BtcfBlocks.get("dragon_vessel") instanceof ArcaneVesselBlock, "vessel block has its own class");
        h.assertTrue(EndgameRegistry.soulUrn() instanceof io.github.neworangecatfish.btcf.endgame.soul.SoulUrnItem, "soul urn item class");
        h.assertTrue(EndgameRegistry.arcaneScroll() instanceof ArcaneScrollItem, "arcane scroll item class");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void beaconBaseTagsMatchTheBtwTable(GameTestHelper h) {
        h.assertTrue(Blocks.GOLD_BLOCK.defaultBlockState().is(BeaconKind.HASTE.baseTag), "gold = haste");
        h.assertTrue(Blocks.DIAMOND_BLOCK.defaultBlockState().is(BeaconKind.FORTUNE.baseTag), "diamond = fortune");
        h.assertTrue(Blocks.EMERALD_BLOCK.defaultBlockState().is(BeaconKind.LOOTING.baseTag), "emerald = looting");
        h.assertTrue(Blocks.LAPIS_BLOCK.defaultBlockState().is(BeaconKind.TRUE_SIGHT.baseTag), "lapis = true sight");
        h.assertTrue(Blocks.GLOWSTONE.defaultBlockState().is(BeaconKind.NIGHT_VISION.baseTag), "glowstone = night vision");
        h.assertTrue(Blocks.IRON_BLOCK.defaultBlockState().is(BeaconKind.MAGNETIC_POLE.baseTag), "iron = magnetic pole");
        h.assertTrue(Blocks.GLASS.defaultBlockState().is(BeaconKind.DECORATIVE.baseTag), "glass = decorative");
        h.assertTrue(BtcfBlocks.get("soulforged_steel_block").defaultBlockState().is(BeaconKind.SPAWN_ANCHOR.baseTag), "soulforged steel = spawn anchor");
        h.assertTrue(BtcfBlocks.get("companion_cube").defaultBlockState().is(BeaconKind.COMPANION.baseTag), "companion cube = companion");
        h.assertTrue(BtcfBlocks.get("spider_eye_block").defaultBlockState().is(BeaconKind.JUNGLE_REPEL.baseTag), "spider eye block = jungle repel");
        h.assertTrue(BtcfBeaconBlockEntity.kindFor(Blocks.DIRT.defaultBlockState()) == null, "dirt is no base");
        h.succeed();
    }

    // ---------------------------------------------------------------- beacon pyramid

    @GameTest(template = "endgame_arena", batch = B)
    public static void beaconPyramidLevelsFollowTheLayers(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.DIAMOND_BLOCK, 1);
        update(h, be);
        h.assertTrue(be.getLevels() == 1 && be.getKind() == BeaconKind.FORTUNE, "level 1 fortune, got " + be.getLevels() + " " + be.getKind());
        // add layers 2 and 3
        for (int n = 2; n <= 3; n++) for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) h.setBlock(BEACON.offset(x, -n, z), Blocks.DIAMOND_BLOCK);
        update(h, be);
        h.assertTrue(be.getLevels() == 3, "level 3, got " + be.getLevels());
        // a hole in layer 2 caps the beacon at level 1 even though layer 3 is complete
        h.setBlock(BEACON.offset(1, -2, 0), Blocks.DIRT);
        update(h, be);
        h.assertTrue(be.getLevels() == 1, "gap at layer 2 gives level 1, got " + be.getLevels());
        h.setBlock(BEACON.offset(1, -2, 0), Blocks.DIAMOND_BLOCK);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) h.setBlock(BEACON.offset(x, -4, z), Blocks.DIAMOND_BLOCK);
        update(h, be);
        h.assertTrue(be.getLevels() == 4, "level 4, got " + be.getLevels());
        BeaconLocations loc = BeaconLocations.get(h.getLevel());
        h.assertTrue(loc.at(h.absolutePos(BEACON)) != null && loc.at(h.absolutePos(BEACON)).level == 4, "beacon is in the location list at level 4");
        // wrong base block: not an effect block
        h.setBlock(BEACON.below(), Blocks.DIRT);
        update(h, be);
        h.assertTrue(be.getLevels() == 0 && be.getKind() == null, "dirt base turns the beacon off");
        h.assertTrue(loc.at(h.absolutePos(BEACON)) == null, "off beacon left the list");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void beaconNeedsOpenSky(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.LAPIS_BLOCK, 1);
        update(h, be);
        h.assertTrue(be.getLevels() == 1, "open sky: on");
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), h.absolutePos(BEACON), false);
        update(h, be);
        h.assertTrue(be.getLevels() == 0, "no sky: off");
        // real check under a roof of its own: the column above does not reach the sky. Sky light follows a few ticks later.
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), h.absolutePos(BEACON), null);
        h.setBlock(BEACON.above(4), Blocks.STONE);
        h.succeedWhen(() -> {
            h.assertTrue(!BtcfBeaconBlockEntity.canSeeSky(h.getLevel(), h.absolutePos(BEACON)), "real check fails under a roof");
        });
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void beaconEffectRangeIsASquare(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.GOLD_BLOCK, 2);
        update(h, be);
        BeaconLocations loc = BeaconLocations.get(h.getLevel());
        BlockPos c = h.absolutePos(BEACON);
        h.assertTrue(loc.levelAt(BeaconKind.HASTE, c.getX() + 40, c.getZ() - 40) == 2, "40 blocks away on both axes is in range");
        h.assertTrue(loc.levelAt(BeaconKind.HASTE, c.getX() + 41, c.getZ()) == 0, "41 blocks away is out");
        h.assertTrue(loc.levelAt(BeaconKind.FORTUNE, c.getX(), c.getZ()) == 0, "other effects are not reported");
        h.succeed();
    }

    // ---------------------------------------------------------------- effects on players

    @GameTest(template = "empty", batch = B)
    public static void potionBeaconsScaleWithLevel(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        BeaconEffects.applyToPlayer(p, BeaconKind.HASTE, 3);
        h.assertTrue(p.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 2, "haste 3 at level 3");
        h.assertTrue(p.getEffect(MobEffects.DIG_SPEED).getDuration() == 180, "180 ticks");
        BeaconEffects.applyToPlayer(p, BeaconKind.FORTUNE, 2);
        h.assertTrue(p.getEffect(EndgameRegistry.FORTUNE.get()).getAmplifier() == 1, "fortune 2");
        BeaconEffects.applyToPlayer(p, BeaconKind.LOOTING, 4);
        h.assertTrue(p.getEffect(EndgameRegistry.LOOTING.get()).getAmplifier() == 3, "looting 4");
        BeaconEffects.applyToPlayer(p, BeaconKind.TRUE_SIGHT, 4);
        h.assertTrue(p.getEffect(EndgameRegistry.TRUE_SIGHT.get()).getAmplifier() == 0, "true sight does not scale");
        BeaconEffects.applyToPlayer(p, BeaconKind.HELLFIRE, 3);
        h.assertTrue(p.getEffect(MobEffects.FIRE_RESISTANCE) != null, "hellfire gives fire resistance");
        BeaconEffects.applyToPlayer(p, BeaconKind.NIGHT_VISION, 1);
        h.assertTrue(p.getEffect(MobEffects.NIGHT_VISION) != null, "night vision");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void nauseaBeaconSkipsCreativeAndFullSteelSuit(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        BeaconEffects.applyToPlayer(p, BeaconKind.NAUSEA, 1);
        h.assertTrue(p.getEffect(MobEffects.CONFUSION) != null, "nausea on a normal player");
        ServerPlayer suit = newPlayer(h);
        suit.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("plate_helmet")));
        suit.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BtcfItems.get("plate_breastplate")));
        suit.setItemSlot(EquipmentSlot.LEGS, new ItemStack(BtcfItems.get("plate_leggings")));
        h.assertTrue(!SoulforgedArmor.wearingFullSuit(suit), "three pieces are not a suit");
        suit.setItemSlot(EquipmentSlot.FEET, new ItemStack(BtcfItems.get("plate_boots")));
        h.assertTrue(SoulforgedArmor.wearingFullSuit(suit) && SoulforgedArmor.wearingHelm(suit) && SoulforgedArmor.wearingBoots(suit), "four pieces are a suit");
        BeaconEffects.applyToPlayer(suit, BeaconKind.NAUSEA, 1);
        h.assertTrue(suit.getEffect(MobEffects.CONFUSION) == null, "full soulforged suit ignores the nausea beacon");
        ServerPlayer creative = newPlayer(h);
        creative.setGameMode(GameType.CREATIVE);
        BeaconEffects.applyToPlayer(creative, BeaconKind.NAUSEA, 1);
        h.assertTrue(creative.getEffect(MobEffects.CONFUSION) == null, "creative ignores the nausea beacon");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void enderSpectaclesAreDetected(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        h.assertTrue(!SoulforgedArmor.wearingEnderSpectacles(p), "no spectacles");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("ender_spectacles")));
        h.assertTrue(SoulforgedArmor.wearingEnderSpectacles(p), "spectacles on the head");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void companionBeaconDropsDung(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        p.moveTo(h.absolutePos(new BlockPos(1, 1, 1)).getX() + 0.5, h.absolutePos(new BlockPos(1, 1, 1)).getY(), h.absolutePos(new BlockPos(1, 1, 1)).getZ() + 0.5);
        h.assertTrue(BeaconEffects.dropDung(p), "dung dropped");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(3)).isEmpty(), "a dung item entity exists");
        h.succeed();
    }

    // ---------------------------------------------------------------- looting and fortune

    @GameTest(template = "endgame_arena", batch = B)
    public static void lootingBeaconRaisesTheLootingLevelWhereTheMobDies(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.EMERALD_BLOCK, 3);
        update(h, be);
        Mob cow = EntityType.COW.create(h.getLevel());
        BlockPos at = h.absolutePos(BEACON.offset(10, 0, 0));
        cow.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        LootingLevelEvent e = new LootingLevelEvent(cow, h.getLevel().damageSources().generic(), 1);
        BeaconEvents.looting(e);
        h.assertTrue(e.getLootingLevel() == 3, "level 3 beacon beats looting 1 with 3, got " + e.getLootingLevel());
        Mob far = EntityType.COW.create(h.getLevel());
        BlockPos farAt = h.absolutePos(BEACON.offset(100, 0, 0));
        far.moveTo(farAt.getX() + 0.5, farAt.getY(), farAt.getZ() + 0.5);
        LootingLevelEvent e2 = new LootingLevelEvent(far, h.getLevel().damageSources().generic(), 1);
        BeaconEvents.looting(e2);
        h.assertTrue(e2.getLootingLevel() == 1, "out of range of the square (range 40), got " + e2.getLootingLevel());
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void fortunePotionCountsOnlyWhileBreaking(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        BeaconEffects.applyToPlayer(p, BeaconKind.FORTUNE, 2); // amplifier 1 => fortune 2, as in BTW the higher one counts
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(Enchantments.BLOCK_FORTUNE, 1);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
        BeaconEvents.fortune(new BlockEvent.BreakEvent(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)), Blocks.DIAMOND_ORE.defaultBlockState(), p));
        h.assertTrue(EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, pick) == 2, "fortune 2 beats the pick's 1 while breaking");
        BeaconEvents.playerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, pick) == 1, "back to fortune 1 after the tick");
        ItemStack plain = new ItemStack(Items.IRON_PICKAXE);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, plain);
        BeaconEvents.fortune(new BlockEvent.BreakEvent(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)), Blocks.DIAMOND_ORE.defaultBlockState(), p));
        h.assertTrue(EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, plain) == 2, "plain pick gets fortune 2");
        BeaconEvents.playerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, plain) == 0 && (plain.getTag() == null || !plain.getTag().contains("Enchantments")), "fully clean after the tick, tag=" + plain.getTag());
        h.succeed();
    }

    // ---------------------------------------------------------------- hellfire, magnetic

    @GameTest(template = "endgame_arena", batch = B)
    public static void hellfireBeaconSetsItsPyramidShellOnFire(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.OBSIDIAN, 2); // base block does not matter for the forced state
        h.setBlock(BEACON.offset(3, -3, 0), Blocks.STONE); // fire needs a floor to stay lit; the ring outside the bottom level sits on the ground
        be.setPowerState(h.getLevel(), BeaconKind.HELLFIRE, 2);
        h.assertBlock(BEACON.offset(2, -1, 2), b -> b == Blocks.FIRE, "fire on the corner step of layer 2 (y of beacon - 1)");
        h.assertBlock(BEACON.offset(1, 0, 1), b -> b == Blocks.FIRE, "fire on the ring of layer 1 beside the beacon");
        h.assertBlock(BEACON.offset(3, -2, 0), b -> b == Blocks.FIRE, "fire in the ring just outside the bottom level");
        h.assertBlock(BEACON.offset(0, 1, 0), b -> b != Blocks.FIRE, "no fire above the beacon");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void ironBeaconIsADoubledMagneticPoint(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, Blocks.IRON_BLOCK, 1);
        update(h, be);
        BeaconLocations loc = BeaconLocations.get(h.getLevel());
        BeaconLocations.Point p = loc.at(h.absolutePos(BEACON));
        h.assertTrue(p != null && p.fieldLevel() == 2, "iron level 1 has field level 2");
        BlockPos c = h.absolutePos(BEACON);
        // beacons of other tests in the same world add their own field, so measure this one alone
        for (BeaconLocations.Point other : new java.util.ArrayList<>(loc.points())) if (!other.pos.equals(c)) loc.remove(other.pos);
        double s = loc.magneticStrengthAt(c.getX() + 0.5 + 10, c.getZ() + 0.5);
        h.assertTrue(s > 0 && Math.abs(s - 0.08) < 0.02, "field level 2 at 10 blocks, got " + s);
        h.assertTrue(loc.magneticStrengthAt(c.getX() + 0.5 + 25, c.getZ() + 0.5) < 0, "out of its 20 block range");
        h.succeed();
    }

    // ---------------------------------------------------------------- respawn beacon

    @GameTest(template = "endgame_arena", batch = B)
    public static void steelBeaconBindsAndRespawnsThePlayer(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, BtcfBlocks.get("soulforged_steel_block"), 2);
        update(h, be);
        h.assertTrue(be.getKind() == BeaconKind.SPAWN_ANCHOR && be.getLevels() == 2, "steel level 2 spawn anchor");
        ServerPlayer p = newPlayer(h);
        BlockPos abs = h.absolutePos(BEACON);
        h.assertTrue(RespawnBeacons.tryBind(p, h.getLevel(), abs, be, ItemStack.EMPTY), "right click binds");
        h.assertTrue(RespawnBeacons.binding(p) != null && RespawnBeacons.binding(p).pos().equals(abs), "binding stored");
        h.assertTrue(!RespawnBeacons.tryBind(p, h.getLevel(), abs, be, ItemStack.EMPTY), "second bind inside 60 ticks is ignored (no sound)");
        // death 1500 blocks away on x: level 2 reaches 2000
        p.moveTo(abs.getX() + 1500.5, abs.getY(), abs.getZ() + 0.5);
        RespawnBeacons.recordDeath(p, h.getLevel());
        int[] lv = new int[1];
        h.assertTrue(RespawnBeacons.validate(p, lv) == RespawnResult.VALID && lv[0] == 2, "valid at 1500 blocks with level 2");
        p.moveTo(abs.getX() + 2500.5, abs.getY(), abs.getZ() + 0.5);
        RespawnBeacons.recordDeath(p, h.getLevel());
        h.assertTrue(RespawnBeacons.validate(p, null) == RespawnResult.OUT_OF_RANGE, "out of range at 2500 blocks");
        // respawn beside the beacon
        p.moveTo(abs.getX() + 5.5, abs.getY(), abs.getZ() + 0.5);
        RespawnBeacons.recordDeath(p, h.getLevel());
        BlockPos spot = RespawnBeacons.findSpot(h.getLevel(), abs, 2, h.getLevel().random);
        h.assertTrue(spot != null, "a free spot exists near the beacon");
        h.assertTrue(Math.abs(spot.getX() - abs.getX()) <= 4 && Math.abs(spot.getZ() - abs.getZ()) <= 4, "spot is within the pyramid radius spread");
        // beacon gone -> missing
        h.setBlock(BEACON, Blocks.AIR);
        h.assertTrue(RespawnBeacons.validate(p, null) == RespawnResult.MISSING, "broken beacon is missing");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void respawnAtBeaconMovesThePlayer(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, BtcfBlocks.get("soulforged_steel_block"), 3);
        update(h, be);
        ServerPlayer p = newPlayer(h);
        BlockPos abs = h.absolutePos(BEACON);
        RespawnBeacons.bind(p, h.getLevel(), abs);
        p.moveTo(abs.getX() - 500.5, abs.getY(), abs.getZ() + 0.5); // death spot, 500 away; level 3 has no range limit
        RespawnBeacons.recordDeath(p, h.getLevel());
        p.moveTo(abs.getX() + 100.5, abs.getY() + 40, abs.getZ() + 0.5); // where vanilla put the new body
        RespawnResult r = RespawnBeacons.respawnAtBeacon(p);
        h.assertTrue(r == RespawnResult.VALID, "respawn result " + r);
        h.assertTrue(Math.abs(p.getX() - abs.getX()) <= 7 && Math.abs(p.getZ() - abs.getZ()) <= 7, "moved beside the beacon, at " + p.blockPosition());
        h.assertTrue(be.playerRespawned, "beacon remembers the respawn for its sound");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void deathWithABoundBeaconDropsRottenFleshNotMysteryMeat(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, BtcfBlocks.get("soulforged_steel_block"), 2);
        update(h, be);
        ServerPlayer p = newPlayer(h);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos abs = h.absolutePos(BEACON);
        io.github.neworangecatfish.btcf.player.BtcfPlayerData d = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(p);
        if (d != null) d.lastAssignTime = 0;
        p.moveTo(abs.getX() + 3.5, abs.getY(), abs.getZ() + 0.5);
        h.assertTrue(!io.github.neworangecatfish.btcf.death.PlayerDeathDrops.boundBeacon.test(p), "unbound player has no beacon");
        RespawnBeacons.bind(p, h.getLevel(), abs);
        RespawnBeacons.recordDeath(p, h.getLevel());
        h.assertTrue(io.github.neworangecatfish.btcf.death.PlayerDeathDrops.boundBeacon.test(p), "bound to a working steel beacon");
        var area = new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(4);
        for (var it : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area)) it.discard();
        io.github.neworangecatfish.btcf.death.PlayerDeathDrops.drops(p, p.damageSources().generic(), 0, 199);
        int rotten = 0, raw = 0;
        for (var it : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area)) {
            if (it.getItem().is(net.minecraft.world.item.Items.ROTTEN_FLESH)) rotten += it.getItem().getCount();
            if (net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem().getItem()).getPath().equals("raw_mystery_meat")) raw += it.getItem().getCount();
        }
        h.assertTrue(rotten >= 2 && raw == 0, "rotten flesh " + rotten + " raw mystery meat " + raw);
        RespawnBeacons.clear(p);
        h.assertTrue(!io.github.neworangecatfish.btcf.death.PlayerDeathDrops.boundBeacon.test(p), "cleared binding means no beacon");
        h.succeed();
    }

    /** BTW 3.0.1: dying where the beacon cannot reach cuts the binding. */
    @GameTest(template = "endgame_arena", batch = B)
    public static void dyingOutOfRangeOfTheBeaconUnbinds(GameTestHelper h) {
        BtcfBeaconBlockEntity be = pyramid(h, BtcfBlocks.get("soulforged_steel_block"), 2);
        update(h, be);
        ServerPlayer p = newPlayer(h);
        BlockPos abs = h.absolutePos(BEACON);
        RespawnBeacons.bind(p, h.getLevel(), abs);
        p.moveTo(abs.getX() + 2500.5, abs.getY(), abs.getZ() + 0.5);
        RespawnBeacons.recordDeath(p, h.getLevel());
        h.assertTrue(io.github.neworangecatfish.btcf.death.PlayerDeathDrops.boundBeacon.test(p),
                "still bound while dying far away, so the drops are the bound player's");
        p.moveTo(abs.getX() + 5.5, abs.getY(), abs.getZ() + 0.5);
        io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents.respawn(
                new net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(p, false));
        h.assertTrue(RespawnBeacons.binding(p) == null, "the respawn out of range unbinds");

        RespawnBeacons.bind(p, h.getLevel(), abs);
        p.moveTo(abs.getX() + 100.5, abs.getY(), abs.getZ() + 0.5);
        RespawnBeacons.recordDeath(p, h.getLevel());
        io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents.respawn(
                new net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(p, false));
        h.assertTrue(RespawnBeacons.binding(p) != null, "a working beacon in range keeps the binding");
        h.succeed();
    }

    // ---------------------------------------------------------------- infernal enchanter

    /** Shelves in a checkerboard: BTW counts one only with air beside it. */
    private static void bookshelves(GameTestHelper h, BlockPos center, int count) {
        int placed = 0;
        for (int x = -6; x <= 6 && placed < count; x++) for (int z = -6; z <= 6 && placed < count; z++) {
            if (Math.abs(x) <= 2 && Math.abs(z) <= 2 || (x + z) % 2 != 0) continue;
            h.setBlock(center.offset(x, 0, z), Blocks.BOOKSHELF);
            placed++;
        }
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void infernalEnchanterSpendsLevelsAndScroll(GameTestHelper h) {
        BlockPos table = new BlockPos(6, 1, 6);
        h.setBlock(table, EndgameRegistry.infernalEnchanterBlock());
        bookshelves(h, table, 20);
        ServerPlayer p = newPlayer(h);
        p.giveExperienceLevels(40);
        InfernalEnchanterMenu m = new InfernalEnchanterMenu(1, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(table)));
        h.assertTrue(m.bookshelves() == 20, "counts 20 bookshelves, got " + m.bookshelves());
        ItemStack scroll = ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(BtcfItems.get("steel_sword"));
        m.table().setItem(0, scroll);
        m.table().setItem(1, sword);
        // sharpness max 5: 6,12,18,24,30
        h.assertTrue(m.costOf(0) == 6 && m.costOf(2) == 18 && m.costOf(4) == 30, "ladder 6/12/18/24/30, got " + m.costOf(0) + "," + m.costOf(2) + "," + m.costOf(4));
        h.assertTrue(!m.clickMenuButton(p, 4), "30 levels needs 30 bookshelves, only 20");
        h.assertTrue(m.clickMenuButton(p, 2), "power 3 costs 18 levels: enough levels and bookshelves");
        h.assertTrue(p.experienceLevel == 22, "40 - 18 levels, got " + p.experienceLevel);
        h.assertTrue(EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SHARPNESS, sword) == 3, "sharpness 3 on the sword");
        h.assertTrue(m.table().getItem(0).isEmpty(), "scroll used up");
        // second enchant on the same sword costs 30 more per rung (1 existing)
        m.table().setItem(0, ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.UNBREAKING));
        h.assertTrue(m.costOf(0) == 10 + 30, "unbreaking (max 3) on an item with 1 enchant: 10 + 30, got " + m.costOf(0));
        // sharpness again is refused; BTW lets smite go on top of it
        m.table().setItem(0, ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.SHARPNESS));
        h.assertTrue(m.costOf(0) == 0, "same enchantment twice is refused");
        m.table().setItem(0, ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.SMITE));
        h.assertTrue(m.costOf(0) > 0, "smite stacks with sharpness, as in BTW");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void infernalLimitsPerItemMatchBtw(GameTestHelper h) {
        h.assertTrue(InfernalLimits.of(new ItemStack(BtcfItems.get("steel_pickaxe"))).equals(new InfernalLimits.Limits(30, 4)), "steel tool 30/4");
        h.assertTrue(InfernalLimits.of(new ItemStack(BtcfItems.get("plate_helmet"))).equals(new InfernalLimits.Limits(30, 4)), "plate armor 30/4");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.IRON_SWORD)).equals(new InfernalLimits.Limits(25, 2)), "iron 25/2");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.STONE_AXE)).equals(new InfernalLimits.Limits(10, 1)), "stone 10/1");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.GOLDEN_PICKAXE)).equals(new InfernalLimits.Limits(30, 3)), "gold 30/3");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.DIAMOND_SHOVEL)).equals(new InfernalLimits.Limits(30, 2)), "diamond 30/2");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.WOODEN_SWORD)).equals(new InfernalLimits.Limits(20, 2)), "wood 20/2");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.LEATHER_CHESTPLATE)).equals(new InfernalLimits.Limits(10, 2)), "leather 10/2");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.BOW)).equals(new InfernalLimits.Limits(30, 3)), "bow 30/3");
        h.assertTrue(InfernalLimits.of(new ItemStack(Items.STICK)).maxCost() == 0, "a stick cannot be enchanted here");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void arcaneScrollKeepsItsEnchantmentInTheTag(GameTestHelper h) {
        ItemStack s = ArcaneScrollItem.of(EndgameRegistry.arcaneScroll(), Enchantments.FIRE_PROTECTION);
        h.assertTrue(ArcaneScrollItem.enchantmentOf(s) == Enchantments.FIRE_PROTECTION, "round trip");
        ItemStack bare = new ItemStack(EndgameRegistry.arcaneScroll());
        bare.getOrCreateTag().putString(ArcaneScrollItem.TAG, "smite");
        h.assertTrue(ArcaneScrollItem.enchantmentOf(bare) == Enchantments.SMITE, "a bare name means minecraft:");
        h.assertTrue(ArcaneScrollItem.enchantmentOf(new ItemStack(EndgameRegistry.arcaneScroll())) == null, "no tag, no enchantment");
        h.assertTrue(s.hasFoil(), "scrolls glow");
        h.succeed();
    }

    // ---------------------------------------------------------------- vessel of the dragon

    @GameTest(template = "empty", batch = B)
    public static void vesselSwallowsOrbsAndSpillsDragonXpFirst(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, BtcfBlocks.get("dragon_vessel"));
        ArcaneVesselBlockEntity be = (ArcaneVesselBlockEntity) h.getBlockEntity(pos);
        BlockPos abs = h.absolutePos(pos);
        ExperienceOrb regular = new ExperienceOrb(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ() + 0.5, 50);
        h.getLevel().addFreshEntity(regular);
        h.assertTrue(ArcaneVesselBlock.absorb(h.getLevel(), abs, regular), "orb in the open top is swallowed");
        h.assertTrue(be.regularXp() == 50 && regular.isRemoved(), "50 regular xp stored, orb gone");
        ExperienceOrb dragon = new ExperienceOrb(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ() + 0.5, 30);
        DragonXp.mark(dragon);
        h.getLevel().addFreshEntity(dragon);
        ArcaneVesselBlock.absorb(h.getLevel(), abs, dragon);
        h.assertTrue(be.dragonXp() == 30 && be.regularXp() == 50, "dragon xp is kept apart");
        h.assertTrue(ArcaneVesselBlockEntity.visualLevel(be.totalXp()) == 0 || ArcaneVesselBlockEntity.visualLevel(be.totalXp()) == 1, "80 of 1000 is visual level 0 or 1");
        h.assertTrue(be.comparatorSignal() == (int) Math.floor(80 / 1000.0 * 14) + 1, "comparator signal");
        be.spillOne(h.getLevel(), net.minecraft.core.Direction.NORTH);
        h.assertTrue(be.dragonXp() == 10 && be.regularXp() == 50, "first spill is dragon xp, 20 of 30 points, got " + be.dragonXp());
        be.spillOne(h.getLevel(), net.minecraft.core.Direction.NORTH);
        h.assertTrue(be.dragonXp() == 0 && be.regularXp() == 50, "second spill finishes the dragon xp (10 points)");
        be.spillOne(h.getLevel(), net.minecraft.core.Direction.NORTH);
        h.assertTrue(be.regularXp() == 30, "then regular xp, 20 points per orb");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void vesselIsCappedAt1000AndEjectsOnBreak(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, BtcfBlocks.get("dragon_vessel"));
        ArcaneVesselBlockEntity be = (ArcaneVesselBlockEntity) h.getBlockEntity(pos);
        be.setRegularXp(990);
        BlockPos abs = h.absolutePos(pos);
        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ() + 0.5, 50);
        h.getLevel().addFreshEntity(orb);
        ArcaneVesselBlock.absorb(h.getLevel(), abs, orb);
        h.assertTrue(be.totalXp() == 1000, "filled to the cap");
        h.assertTrue(!orb.isRemoved() && orb.getValue() == 40, "40 points stay in the orb, got " + orb.getValue());
        orb.discard();
        h.assertTrue(!ArcaneVesselBlock.absorb(h.getLevel(), abs, new ExperienceOrb(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ() + 0.5, 5)), "full vessel takes nothing");
        be.setDragonXp(100);
        be.setRegularXp(900);
        long before = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(abs).inflate(5)).size();
        h.setBlock(pos, Blocks.AIR); // onRemove -> ejectAll
        long after = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(abs).inflate(5)).size();
        h.assertTrue(after - before == 50, "1000 xp comes out as 50 orbs of 20, got " + (after - before));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareVessel")
    public static void nightmareVesselHolds100000AndEjectsBigOrbs(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, BtcfBlocks.get("dragon_vessel"));
        ArcaneVesselBlockEntity be = (ArcaneVesselBlockEntity) h.getBlockEntity(pos);
        be.forceCapacity(ArcaneVesselBlockEntity.NIGHTMARE_MAX_XP);
        be.setRegularXp(5000);
        BlockPos abs = h.absolutePos(pos);
        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.9, abs.getZ() + 0.5, 700);
        h.getLevel().addFreshEntity(orb);
        h.assertTrue(ArcaneVesselBlock.absorb(h.getLevel(), abs, orb) && be.totalXp() == 5700, "a 700 point orb fits far above 1000, total " + be.totalXp());
        h.assertTrue(be.comparatorSignal() == (int) Math.floor(5700 / 100000.0 * 14) + 1, "the comparator scales to 100000");
        long before = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(abs).inflate(5)).size();
        h.setBlock(pos, Blocks.AIR);
        long after = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(abs).inflate(5)).size();
        h.assertTrue(after - before == 6, "5700 xp comes out as 6 orbs of up to 1000, got " + (after - before));
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void playersCannotPickUpDragonOrbs(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), 0, 0, 0, 10);
        PlayerXpEvent.PickupXp normal = new PlayerXpEvent.PickupXp(p, orb);
        MinecraftForge.EVENT_BUS.post(normal);
        h.assertTrue(!normal.isCanceled(), "regular orb can be picked up");
        DragonXp.mark(orb);
        PlayerXpEvent.PickupXp dragon = new PlayerXpEvent.PickupXp(p, orb);
        MinecraftForge.EVENT_BUS.post(dragon);
        h.assertTrue(dragon.isCanceled(), "dragon orb pickup is cancelled");
        h.succeed();
    }

    // ---------------------------------------------------------------- soul urn

    @GameTest(template = "arena", batch = B)
    public static void soulOnSnowStackMakesASnowGolem(GameTestHelper h) {
        BlockPos base = new BlockPos(3, 1, 1);
        // Vanilla spawns a golem when the head is placed on a finished body, so place the head first.
        h.setBlock(base.above(2), Blocks.CARVED_PUMPKIN);
        h.setBlock(base, Blocks.SNOW_BLOCK);
        h.setBlock(base.above(), Blocks.SNOW_BLOCK);
        String before = "abs=" + h.absolutePos(base) + " level=" + h.getLevel().getBlockState(h.absolutePos(base)) + " / " + h.getBlockState(base) + " / " + h.getBlockState(base.above()) + " / " + h.getBlockState(base.above(2))
                + " heads=" + h.getBlockState(base.above(2)).is(SoulStructures.GOLEM_HEADS) + " snow=" + h.getBlockState(base).is(SoulStructures.SNOW_BODY);
        boolean r = SoulStructures.attempt(h.getLevel(), h.absolutePos(base));
        h.assertTrue(r, "soul on the snow body builds; before: " + before);
        h.assertBlock(base.above(2), b -> b == Blocks.AIR, "the build is used up");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.SnowGolem.class, new net.minecraft.world.phys.AABB(h.absolutePos(base)).inflate(3)).isEmpty(), "a snow golem exists");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void soulOnIronTMakesAnIronGolem(GameTestHelper h) {
        BlockPos base = new BlockPos(3, 1, 1);
        // Vanilla spawns a golem when the head is placed on a finished body, so place the head first.
        h.setBlock(base.above(2), Blocks.JACK_O_LANTERN);
        h.setBlock(base, Blocks.IRON_BLOCK);
        h.setBlock(base.above(), Blocks.IRON_BLOCK);
        h.setBlock(base.above().east(), Blocks.IRON_BLOCK);
        h.setBlock(base.above().west(), Blocks.IRON_BLOCK);
        h.assertTrue(SoulStructures.attempt(h.getLevel(), h.absolutePos(base.above(2))), "soul on the head builds");
        h.assertBlock(base.above().east(), b -> b == Blocks.AIR, "the arms are used up");
        var golems = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, new net.minecraft.world.phys.AABB(h.absolutePos(base)).inflate(3));
        h.assertTrue(golems.size() == 1 && golems.get(0).isPlayerCreated(), "one player made iron golem");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void soulOnWitherBuildSummonsAWither(GameTestHelper h) {
        try (WitherFlag flag = new WitherFlag(h)) {
            BlockPos mid = new BlockPos(3, 3, 3);
            for (int dz = -1; dz <= 1; dz++) {
                h.setBlock(mid.offset(0, -1, dz), Blocks.BONE_BLOCK);
                h.setBlock(mid.offset(0, 0, dz), dz == 0 ? EndgameRegistry.INFUSED_WALL_SKULL.get() : EndgameRegistry.INFUSED_SKULL.get()); // the middle one hangs on a wall
            }
            h.setBlock(mid.offset(0, -2, 0), Blocks.BONE_BLOCK);
            h.assertTrue(!SoulStructures.attempt(h.getLevel(), h.absolutePos(mid.offset(0, 0, 5))), "nothing to build away from the pattern");
            h.assertTrue(SoulStructures.attempt(h.getLevel(), h.absolutePos(mid.offset(0, -2, 0))), "soul on the bottom block builds the wither");
            h.assertBlock(mid, b -> b == Blocks.AIR, "skull used up");
            h.assertBlock(mid.offset(0, -1, 1), b -> b == Blocks.AIR, "bone used up");
            var withers = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.boss.wither.WitherBoss.class, new net.minecraft.world.phys.AABB(h.absolutePos(mid)).inflate(6));
            h.assertTrue(withers.size() == 1, "one wither");
            withers.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        }
    }

    @GameTest(template = "arena", batch = B)
    public static void urnHittingACreaturePossessesIt(GameTestHelper h) {
        Mob cow = EntityType.COW.create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(3, 1, 3));
        cow.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        h.getLevel().addFreshEntity(cow);
        UrnEntity urn = new UrnEntity(h.getLevel(), at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        urn.onHit(new EntityHitResult(cow));
        h.assertTrue(urn.isRemoved(), "urn is used up");
        h.assertTrue(Possession.isPossessed(cow), "cow is possessed");
        h.assertTrue(Possession.level(cow) == 1, "possession starts at level 1");
        // the soul jumps to a creature within 16 blocks when the host dies (the first one found takes it; other tests may leave animals around)
        Mob pig = EntityType.PIG.create(h.getLevel());
        pig.moveTo(at.getX() + 2.5, at.getY(), at.getZ() + 0.5);
        h.getLevel().addFreshEntity(pig);
        Possession.died(new net.minecraftforge.event.entity.living.LivingDeathEvent(cow, DamageSource.class.cast(h.getLevel().damageSources().generic())));
        var near = h.getLevel().getEntitiesOfClass(Mob.class, cow.getBoundingBox().inflate(16), m -> m != cow && Possession.isPossessed(m));
        h.assertTrue(near.size() == 1, "exactly one creature took the soul, " + near.size());
        h.assertTrue(!Possession.canSoulAffect(near.get(0)), "a possessed creature cannot be possessed again");
        near.get(0).getPersistentData().remove(Possession.TAG);
        near.get(0).getPersistentData().remove(Possession.LEVEL_TAG);
        cow.discard();
        pig.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void looseSoulFindsACreatureNearby(GameTestHelper h) {
        Mob sheep = EntityType.SHEEP.create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(3, 1, 3));
        sheep.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        h.getLevel().addFreshEntity(sheep);
        UrnEntity urn = new UrnEntity(h.getLevel(), at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        urn.onHit(new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5), net.minecraft.core.Direction.UP, at, false));
        h.assertTrue(Possession.isPossessed(sheep), "a loose soul possesses a creature within 4 blocks");
        sheep.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void jungleRepelBeaconRule(GameTestHelper h) {
        // pure lookups on an empty list: nothing repels
        h.assertTrue(!BeaconEffects.jungleSpiderRepelled(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)).offset(100000, 0, 100000)), "no repel beacon far away");
        h.succeed();
    }
}
