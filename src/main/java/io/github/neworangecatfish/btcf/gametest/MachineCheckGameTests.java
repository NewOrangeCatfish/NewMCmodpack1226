package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.VesselBlockEntity;
import io.github.neworangecatfish.btcf.machine.DispenserRules;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.DetectorLogicBlock;
import io.github.neworangecatfish.btcf.machine.block.LensBlock;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** What the line by line check of machines, heat and storage against BTW CE changed (docs/threads/machines-check.md). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineCheckGameTests {

    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static void place(GameTestHelper h, net.minecraft.world.level.block.state.BlockState state) {
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(AT, state);
    }

    /** Right click on a face of the block at {@link #AT}, at height {@code y} within the block. */
    private static void click(GameTestHelper h, ServerPlayer p, Direction face, double y, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos abs = h.absolutePos(AT);
        Vec3 at = new Vec3(abs.getX() + 0.5 + face.getStepX() * 0.5, abs.getY() + y, abs.getZ() + 0.5 + face.getStepZ() * 0.5);
        h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(at, face, abs, false));
    }

    private static ItemEntity drop(GameTestHelper h, ItemStack stack, double x, double y, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static int lying(GameTestHelper h, Item item) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(AT)).inflate(2.5))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    // ---------------------------------------------------------------- brick oven without a screen

    @GameTest(template = "arena", batch = "mc_oven_clicks")
    public static void theBrickOvenIsWorkedByClicksOnItsFront(GameTestHelper h) {
        place(h, HeatRegistry.OVEN.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        OvenBlockEntity oven = (OvenBlockEntity) h.getBlockEntity(AT);

        ItemStack beef = new ItemStack(Items.BEEF, 5);
        click(h, p, Direction.NORTH, 0.75, beef);
        h.assertTrue(beef.getCount() == 4 && oven.getItem(OvenBlockEntity.INPUT).getCount() == 1, "one piece goes in");
        h.assertTrue(p.containerMenu == p.inventoryMenu, "no screen opens");

        ItemStack dust = new ItemStack(io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST.get(), 4);
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(dust, null) == 25, "saw dust is kindling (25)");
        click(h, p, Direction.NORTH, 0.2, dust);
        h.assertTrue(oven.fuel() > 0 && dust.getCount() < 4, "saw dust feeds the oven: " + oven.fuel());
        oven.setFuel(0);
        ItemStack coal = new ItemStack(Items.COAL, 10);
        click(h, p, Direction.NORTH, 0.2, coal);
        h.assertTrue(oven.fuel() > 0 && coal.getCount() < 10, "the lower part takes fuel: " + oven.fuel());
        h.assertTrue(!oven.lit(), "fuel alone does not light it");

        p.getInventory().clearContent();
        click(h, p, Direction.NORTH, 0.75, ItemStack.EMPTY);
        h.assertTrue(oven.getItem(OvenBlockEntity.INPUT).isEmpty() && p.getInventory().countItem(Items.BEEF) == 1,
                "a click on the loaded oven takes the food out");

        ItemStack other = new ItemStack(Items.BEEF, 2);
        click(h, p, Direction.EAST, 0.75, other);
        h.assertTrue(other.getCount() == 2 && oven.getItem(OvenBlockEntity.INPUT).isEmpty(), "only the front takes anything");
        h.assertTrue(!oven.canPlaceItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF))
                && !oven.canPlaceItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL)), "a hopper can feed it nothing");
        succeed(h, p);
    }

    /** An oven filled through the old screen (or by a hopper) gives everything back on one click. */
    @GameTest(template = "arena", batch = "mc_oven_old")
    public static void anOvenFromAnOlderWorldGivesEverythingBack(GameTestHelper h) {
        place(h, HeatRegistry.OVEN.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        OvenBlockEntity oven = (OvenBlockEntity) h.getBlockEntity(AT);
        oven.setItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF, 7));
        oven.setItem(OvenBlockEntity.OUTPUT, new ItemStack(Items.COOKED_PORKCHOP, 3));
        p.getInventory().clearContent();
        click(h, p, Direction.NORTH, 0.75, ItemStack.EMPTY);
        h.assertTrue(oven.isEmpty(), "the oven is empty afterwards");
        h.runAfterDelay(5, () -> {
            int beef = p.getInventory().countItem(Items.BEEF) + lying(h, Items.BEEF);
            int pork = p.getInventory().countItem(Items.COOKED_PORKCHOP) + lying(h, Items.COOKED_PORKCHOP);
            h.assertTrue(beef == 7 && pork == 3, "nothing lost: " + beef + " beef, " + pork + " pork");
            succeed(h, p);
        });
    }

    // ---------------------------------------------------------------- mill stone without a screen

    @GameTest(template = "arena", batch = "mc_mill_clicks")
    public static void theMillStoneTakesOneItemByHandAndGivesItBack(GameTestHelper h) {
        place(h, MachineRegistry.MILLSTONE.get().defaultBlockState());
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        MillstoneBlockEntity mill = BlockEntityHost.unwrap(h.getBlockEntity(AT), MillstoneBlockEntity.class);
        Item wheat = BtcfItems.get("wheat");
        ItemStack held = new ItemStack(wheat, 5);
        click(h, p, Direction.NORTH, 0.5, held);
        h.assertTrue(held.getCount() == 4 && mill.getItem(0).getCount() == 1, "one item goes on");
        h.assertTrue(p.containerMenu == p.inventoryMenu, "no screen opens");
        click(h, p, Direction.NORTH, 0.5, held);
        h.assertTrue(mill.getItem(0).isEmpty() && held.getCount() == 4, "a loaded stone gives the item back and takes none");
        mill.setItem(0, new ItemStack(wheat)); // left there by a hopper or an older version
        click(h, p, Direction.NORTH, 0.5, ItemStack.EMPTY);
        h.assertTrue(mill.getItem(0).isEmpty(), "an empty hand empties it too");
        h.runAfterDelay(3, () -> {
            h.assertTrue(lying(h, wheat) == 2, "both are out on the ground: " + lying(h, wheat));
            succeed(h, p);
        });
    }

    // ---------------------------------------------------------------- hopper

    @GameTest(template = "arena", batch = "mc_hopper_arrow", timeoutTicks = 100)
    public static void aHopperTakesAnArrowThatSticksInItsTop(GameTestHelper h) {
        place(h, MachineRegistry.HOPPER.get().defaultBlockState());
        MechanicalHopperBlockEntity hopper = BlockEntityHost.unwrap(h.getBlockEntity(AT), MechanicalHopperBlockEntity.class);
        Vec3 from = h.absoluteVec(new Vec3(3.5, 4.5, 3.5));
        Arrow arrow = new Arrow(h.getLevel(), from.x, from.y, from.z);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.setDeltaMovement(0, -0.6, 0);
        h.getLevel().addFreshEntity(arrow);
        h.succeedWhen(() -> {
            h.assertTrue(hopper.getItem(0).is(Items.ARROW), "the arrow is inside");
            h.assertTrue(arrow.isRemoved(), "and gone from the world");
        });
    }

    @GameTest(template = "arena", batch = "mc_hopper_xp", timeoutTicks = 200)
    public static void aPoweredHopperLetsExperienceOutInLotsOfTwenty(GameTestHelper h) {
        h.setBlock(AT.above(), MachineRegistry.HOPPER.get().defaultBlockState());
        BlockPos rel = AT.above();
        MechanicalHopperBlockEntity hopper = BlockEntityHost.unwrap(h.getBlockEntity(rel), MechanicalHopperBlockEntity.class);
        hopper.swallowXp(30);
        MachineTestSupport.power(h, rel, true);
        // the orb is counted the moment it is out: a player of another test nearby may pick it up later
        int[] out = new int[1];
        h.onEachTick(() -> out[0] = Math.max(out[0], h.getLevel()
                .getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(h.absolutePos(AT)).inflate(6))
                .stream().mapToInt(net.minecraft.world.entity.ExperienceOrb::getValue).sum()));
        h.runAfterDelay(80, () -> {
            h.assertTrue(hopper.xp() == 10, "ten stay behind: " + hopper.xp());
            h.assertTrue(out[0] == 20, "one lot of 20 came out: " + out[0]);
            MachineTestSupport.power(h, rel, false);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- block dispenser

    @GameTest(template = "arena", batch = "mc_dispenser_boat")
    public static void theBlockDispenserSwallowsABoat(GameTestHelper h) {
        place(h, MachineRegistry.BLOCK_DISPENSER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        BlockDispenserBlockEntity be = BlockEntityHost.unwrap(h.getBlockEntity(AT), BlockDispenserBlockEntity.class);
        h.setBlock(AT.east().below(), Blocks.STONE);
        var boat = h.spawn(EntityType.BOAT, AT.east());
        h.assertTrue(DispenserRules.consumeEntity(h.getLevel(), h.absolutePos(AT), h.absolutePos(AT.east()), be), "taken");
        h.assertTrue(boat.isRemoved() && be.getItem(0).is(Items.OAK_BOAT), "the boat is an item inside: " + be.getItem(0));
        h.succeed();
    }

    // ---------------------------------------------------------------- lens beam

    @GameTest(template = "machine_hall", batch = "mc_lens_glow", timeoutTicks = 300)
    public static void aBeamGlowsWhereItHitsAndStopsAtWhatStandsInIt(GameTestHelper h) {
        BlockPos lens = new BlockPos(1, 1, 1);
        BlockPos wall = new BlockPos(1, 1, 8);
        h.setBlock(wall, Blocks.STONE);
        h.setBlock(new BlockPos(1, 1, 0), Blocks.GLOWSTONE);
        h.setBlock(lens, MachineRegistry.LENS.get().defaultBlockState().setValue(LensBlock.FACING, Direction.SOUTH));
        ArmorStand[] stand = new ArmorStand[1];
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertBlockProperty(new BlockPos(1, 1, 7), DetectorLogicBlock.GLOW, true);
                    h.assertBlockProperty(new BlockPos(1, 1, 4), DetectorLogicBlock.LIT, true);
                    h.assertBlockProperty(new BlockPos(1, 1, 4), DetectorLogicBlock.GLOW, false);
                })
                .thenExecute(() -> {
                    stand[0] = h.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 4));
                    stand[0].setNoGravity(true);
                })
                .thenWaitUntil(() -> {
                    h.assertBlockProperty(new BlockPos(1, 1, 4), DetectorLogicBlock.GLOW, true);
                    h.assertBlockProperty(new BlockPos(1, 1, 5), DetectorLogicBlock.LIT, false);
                    h.assertBlockProperty(new BlockPos(1, 1, 7), DetectorLogicBlock.GLOW, false);
                })
                .thenExecute(() -> stand[0].discard())
                .thenWaitUntil(() -> h.assertBlockProperty(new BlockPos(1, 1, 7), DetectorLogicBlock.GLOW, true))
                .thenExecute(() -> h.setBlock(new BlockPos(1, 1, 3), Blocks.STONE))
                .thenWaitUntil(() -> {
                    h.assertBlockPresent(Blocks.AIR, new BlockPos(1, 1, 5));
                    h.assertBlockProperty(new BlockPos(1, 1, 2), DetectorLogicBlock.GLOW, true);
                })
                .thenExecute(() -> h.setBlock(lens, Blocks.AIR))
                .thenSucceed();
    }

    // ---------------------------------------------------------------- cauldron

    @GameTest(template = "arena", batch = "mc_vessel_collect", timeoutTicks = 60)
    public static void whatFallsOnACauldronGoesIn(GameTestHelper h) {
        place(h, HeatRegistry.CAULDRON.get().defaultBlockState());
        VesselBlockEntity cauldron = (VesselBlockEntity) h.getBlockEntity(AT);
        ItemEntity item = drop(h, new ItemStack(Items.BEEF, 3), 3.5, 3.3, 3.5);
        h.succeedWhen(() -> {
            h.assertTrue(cauldron.getItem(0).is(Items.BEEF) && cauldron.getItem(0).getCount() == 3, "the beef is inside");
            h.assertTrue(item.isRemoved(), "and gone from the world");
        });
    }

    // ---------------------------------------------------------------- campfire

    @GameTest(template = "arena", batch = "mc_campfire", timeoutTicks = 60)
    public static void aCampfireBurnsWhatFallsInAndNeedsGroundUnderIt(GameTestHelper h) {
        place(h, HeatRegistry.CAMPFIRE.get().defaultBlockState());
        CampfireBlockEntity fire = (CampfireBlockEntity) h.getBlockEntity(AT);
        fire.ignite();
        int before = fire.fire().burn();
        ItemEntity sticks = drop(h, new ItemStack(Items.STICK, 4), 3.5, 2.5, 3.5);
        h.runAfterDelay(20, () -> {
            h.assertTrue(sticks.isRemoved() && fire.fire().burn() > before, "the sticks are fuel: " + before + " to " + fire.fire().burn());
            h.setBlock(AT.below(), Blocks.AIR);
            h.runAfterDelay(3, () -> {
                h.assertBlockPresent(Blocks.AIR, AT);
                h.assertTrue(lying(h, BtcfBlocks.get("campfire").asItem()) == 0, "a used campfire leaves nothing to pick up");
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- kiln

    @GameTest(template = "arena", batch = "mc_kiln")
    public static void aKilnIsLooseBrickAgainAsSoonAsItsFireIsGone(GameTestHelper h) {
        h.setBlock(AT, HeatRegistry.KILN.get());
        h.setBlock(AT.below(), Blocks.STONE);
        h.assertBlockPresent(HeatRegistry.LOOSE_BRICK.get(), AT);
        h.succeed();
    }

    // ---------------------------------------------------------------- vanilla furnace

    @GameTest(template = "arena", batch = "mc_furnace", timeoutTicks = 60)
    public static void aFurnaceBurnsItsFuelWithNothingToCook(GameTestHelper h) {
        place(h, Blocks.FURNACE.defaultBlockState());
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) h.getBlockEntity(AT);
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        h.runAfterDelay(5, () -> {
            h.assertTrue(furnace.getItem(1).getCount() == 1, "one coal is burning");
            h.assertBlockProperty(AT, BlockStateProperties.LIT, true);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- wicker and bark containers

    @GameTest(template = "arena", batch = "mc_bark_box", timeoutTicks = 40)
    public static void aBarkBoxBreaksWhenSteppedOnAndLeavesBark(GameTestHelper h) {
        place(h, BtcfBlocks.get("oak_bark_box").defaultBlockState());
        var stand = h.spawn(EntityType.ARMOR_STAND, AT.above());
        h.getBlockState(AT).getBlock().stepOn(h.getLevel(), h.absolutePos(AT), h.getBlockState(AT), stand);
        stand.discard();
        h.assertBlockPresent(Blocks.AIR, AT);
        h.runAfterDelay(2, () -> {
            h.assertTrue(lying(h, BtcfItems.get("oak_bark")) >= 1, "bark, not the box");
            h.assertTrue(lying(h, BtcfBlocks.get("oak_bark_box").asItem()) == 0, "no box back");
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "mc_hamper")
    public static void aContainerThatLosesItsFloorBreaksIntoParts(GameTestHelper h) {
        place(h, BtcfBlocks.get("hamper").defaultBlockState());
        h.setBlock(AT.below(), Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, AT);
        h.runAfterDelay(2, () -> {
            h.assertTrue(lying(h, BtcfItems.get("hamper")) == 0, "no hamper back");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- campfire block

    @GameTest(template = "arena", batch = "mc_campfire_place")
    public static void aCampfireCannotStandInTheAir(GameTestHelper h) {
        CampfireBlock block = (CampfireBlock) HeatRegistry.CAMPFIRE.get();
        h.assertTrue(!block.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(3, 4, 3))), "nothing under it");
        h.succeed();
    }

    // ---------------------------------------------------------------- what a stoked crucible destroys

    @GameTest(template = "arena", batch = "mc_crucible_burns")
    public static void aStokedCrucibleDestroysFoodWoodAndFlaggedItemsButNeverARecipeInput(GameTestHelper h) {
        place(h, HeatRegistry.CRUCIBLE.get().defaultBlockState());
        var crucible = (io.github.neworangecatfish.btcf.heat.entity.CrucibleBlockEntity) h.getBlockEntity(AT);
        for (Item item : new Item[] {Items.BEEF, Items.OAK_PLANKS, Items.OAK_LOG, Items.WHITE_WOOL, Items.STICK, Items.LEATHER,
                Items.WOODEN_PICKAXE, Items.OAK_DOOR, BtcfItems.get("haft"), BtcfItems.get("wheat"),
                io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST.get()}) {
            h.assertTrue(crucible.destroys(new ItemStack(item)), "destroyed: " + item);
        }
        for (Item item : new Item[] {Items.COBBLESTONE, Items.IRON_INGOT, Items.GOLDEN_APPLE, Items.GOLDEN_CARROT, Items.CHEST,
                Items.NOTE_BLOCK}) {
            h.assertTrue(!crucible.destroys(new ItemStack(item)), "kept: " + item);
        }
        var eaten = new java.util.ArrayList<String>();
        for (var recipe : h.getLevel().getRecipeManager().getAllRecipesFor(io.github.neworangecatfish.btcf.recipe.BtcfRecipeTypes.BULK
                .get(io.github.neworangecatfish.btcf.recipe.BulkSystem.STOKED_CRUCIBLE))) {
            for (var input : recipe.inputs()) {
                for (ItemStack stack : input.displayStacks()) {
                    if (crucible.destroys(stack)) eaten.add(recipe.getId().getPath() + " " + stack.getItem());
                }
            }
        }
        h.assertTrue(eaten.isEmpty(), "recipe inputs that would be destroyed: " + eaten);
        h.succeed();
    }
}
