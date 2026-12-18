package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.addRecipe;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.countItems;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.floor;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.power;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.recipe;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.spawnStack;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.MechanicalConsumer;
import io.github.neworangecatfish.btcf.machine.block.BlockDispenserBlock;
import io.github.neworangecatfish.btcf.machine.block.BuddyBlock;
import io.github.neworangecatfish.btcf.machine.block.DetectorBlock;
import io.github.neworangecatfish.btcf.machine.block.DetectorLogicBlock;
import io.github.neworangecatfish.btcf.machine.block.LensBlock;
import io.github.neworangecatfish.btcf.machine.block.LightBlock;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenu;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipe;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipeKind;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipeSerializer;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the powered machines. Every machine has its own tests. Power is switched on with
 * {@link MechanicalConsumer#setMechOn}, because the power network is another thread's job (push model).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineGameTests {
    private static final String ROOM = "machine_room";
    private static final String HALL = "machine_hall";

    // ---------------------------------------------------------------- recipes

    @GameTest(template = ROOM)
    public static void recipesLoadFromData(GameTestHelper helper) {
        var rm = helper.getLevel().getRecipeManager();
        helper.assertTrue(rm.getAllRecipesFor(MachineRegistry.recipeType(MachineRecipeKind.MILLSTONE)).size() >= 8, "millstone seed recipes");
        helper.assertTrue(rm.getAllRecipesFor(MachineRegistry.recipeType(MachineRecipeKind.SAW)).size() >= 8, "saw seed recipes");
        helper.assertTrue(rm.getAllRecipesFor(MachineRegistry.recipeType(MachineRecipeKind.PISTON_PACKING)).size() >= 8,
                "packing seed recipes");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void recipeNetworkRoundTrip(GameTestHelper helper) {
        MachineRecipe r = recipe("net", MachineRecipeKind.HOPPER_FILTER, Ingredient.of(Items.GRAVEL), Ingredient.of(Items.GLASS_PANE),
                "", "", List.of(new ItemStack(Items.SAND, 2)), List.of(new ItemStack(Items.FLINT)), 0, true);
        MachineRecipeSerializer ser = new MachineRecipeSerializer(MachineRecipeKind.HOPPER_FILTER);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ser.toNetwork(buf, r);
        MachineRecipe back = ser.fromNetwork(r.getId(), buf);
        helper.assertTrue(back.souls && back.results.get(0).is(Items.SAND) && back.results.get(0).getCount() == 2, "results survive");
        helper.assertTrue(back.secondary.get(0).is(Items.FLINT) && back.filter.test(new ItemStack(Items.GLASS_PANE)), "secondary and filter survive");
        helper.assertTrue(back.inputs.get(0).test(new ItemStack(Items.GRAVEL)), "input survives");
        helper.succeed();
    }

    // ---------------------------------------------------------------- millstone

    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void millstoneGrindsWithPower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.POPPY));
        power(helper, pos, true);
        helper.runAfterDelay(150, () -> helper.assertTrue(!be.getItem(0).isEmpty() && be.progress() > 100, "still grinding, progress " + be.progress()));
        helper.runAfterDelay(215, () -> {
            helper.assertTrue(be.getItem(0).isEmpty(), "input consumed after 200 ticks");
            helper.assertTrue(countItems(helper, Items.RED_DYE, pos, 3) == 2, "2 red dye thrown out, was " + countItems(helper, Items.RED_DYE, pos, 3));
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void millstoneIdlesWithoutPower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.POPPY));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(be.progress() == 0 && !be.getItem(0).isEmpty(), "no power, no progress");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void millstoneJamsOnItemWithoutRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.STICK));
        power(helper, pos, true);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(be.contents() == MillstoneBlockEntity.Contents.JAMMED, "jammed, was " + be.contents());
            helper.assertTrue(be.progress() == 0 && !be.getItem(0).isEmpty(), "item stays, no progress");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 150)
    public static void millstoneTakesOneItemOnly(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) helper.getBlockEntity(pos);
        helper.assertTrue(be.getContainerSize() == 1 && be.getMaxStackSize() == 1, "one slot, stack limit 1");
        helper.assertTrue(be.canPlaceItem(0, new ItemStack(Items.POPPY)), "empty slot accepts");
        be.setItem(0, new ItemStack(Items.POPPY));
        helper.assertTrue(!be.canPlaceItem(0, new ItemStack(Items.POPPY)), "full slot refuses (hoppers)");
        helper.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void millstoneNetherrackNauseatesPlayers(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        addRecipe(helper.getLevel(), recipe("mill_netherrack", MachineRecipeKind.MILLSTONE, Ingredient.of(Items.NETHERRACK), null, null,
                null, List.of(new ItemStack(Items.GRAVEL)), List.of(), 0, false));
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.NETHERRACK));
        power(helper, pos, true);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(be.contents() == MillstoneBlockEntity.Contents.NETHERRACK, "netherrack state, was " + be.contents());
            helper.assertTrue(be.progress() > 0, "grinding");
            net.minecraft.world.entity.player.Player near = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel());
            near.setPos(helper.absoluteVec(new Vec3(6.5, 1, 6.5)));
            helper.assertTrue(MillstoneBlockEntity.nauseate(near, helper.absolutePos(pos)), "player in range gets nausea");
            helper.assertTrue(near.hasEffect(MobEffects.CONFUSION), "player is nauseous");
            near.removeAllEffects();
            near.setPos(helper.absoluteVec(new Vec3(30.5, 1, 6.5)));
            helper.assertTrue(!MillstoneBlockEntity.nauseate(near, helper.absolutePos(pos)), "player out of range is fine");
            helper.assertTrue(!near.hasEffect(MobEffects.CONFUSION), "no effect out of range");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- saw

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void sawCutsLogIntoPlanks(GameTestHelper helper) {
        BlockPos saw = new BlockPos(2, 1, 4);
        BlockPos log = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.EAST));
        helper.setBlock(log, Blocks.OAK_LOG);
        power(helper, saw, true);
        helper.runAfterDelay(15, () -> helper.assertTrue(!helper.getBlockState(log).isAir(), "not cut before 20 ticks"));
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(helper.getBlockState(log).isAir(), "log was sawed");
            helper.assertTrue(countItems(helper, Items.OAK_PLANKS, log, 2) == 4, "4 oak planks, was " + countItems(helper, Items.OAK_PLANKS, log, 2));
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void sawIdlesWithoutPower(GameTestHelper helper) {
        BlockPos saw = new BlockPos(2, 1, 4);
        BlockPos log = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.EAST));
        helper.setBlock(log, Blocks.OAK_LOG);
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(!helper.getBlockState(log).isAir(), "unpowered saw does nothing");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void sawLeavesStoneAlone(GameTestHelper helper) {
        BlockPos saw = new BlockPos(2, 1, 4);
        BlockPos stone = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.EAST));
        helper.setBlock(stone, Blocks.STONE);
        power(helper, saw, true);
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(helper.getBlockState(stone).is(Blocks.STONE), "stone has no saw recipe");
            helper.assertTrue(helper.getBlockState(saw).is(MachineRegistry.SAW.get()), "saw is fine");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void sawBreaksLeavesWithoutRecipe(GameTestHelper helper) {
        BlockPos saw = new BlockPos(2, 1, 4);
        BlockPos leaves = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.EAST));
        helper.setBlock(leaves, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        power(helper, saw, true);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(helper.getBlockState(leaves).isAir(), "leaves drop as item when sawed (tag saw_drops_as_item)");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void sawBladeHurtsOnlyWhenPoweredAndInBlade(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        BlockState state = MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.NORTH);
        helper.setBlock(pos, state);
        BlockPos abs = helper.absolutePos(pos);
        ServerLevel level = helper.getLevel();
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        pig.setNoAi(true);
        pig.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.1); // blade zone of a north facing saw
        float before = pig.getHealth();
        MachineRegistry.SAW.get().entityInside(state, level, abs, pig);
        helper.assertTrue(pig.getHealth() == before, "unpowered saw does not hurt");
        BlockState on = state.setValue(MechanicalConsumer.MECH_ON, true);
        MachineRegistry.SAW.get().entityInside(on, level, abs, pig);
        helper.assertTrue(pig.getHealth() == before - 4.0F, "powered blade deals 4 damage, health " + pig.getHealth());
        pig.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 3.0); // far from the blade
        float mid = pig.getHealth();
        MachineRegistry.SAW.get().entityInside(on, level, abs, pig);
        helper.assertTrue(pig.getHealth() == mid, "no damage outside the blade");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void sawBreaksOnOverpower(GameTestHelper helper) {
        MachineTestSupport.clean(helper);
        BlockPos pos = new BlockPos(4, 1, 4);
        helper.setBlock(pos, MachineRegistry.SAW.get());
        BlockPos abs = helper.absolutePos(pos);
        MachineRegistry.SAW.get().overpower(helper.getLevel(), abs, helper.getBlockState(pos));
        helper.assertTrue(helper.getBlockState(pos).isAir(), "saw is gone");
        helper.assertTrue(countItems(helper, Items.STICK, pos, 3) == 2, "drops parts, sticks " + countItems(helper, Items.STICK, pos, 3));
        helper.succeed();
    }

    // ---------------------------------------------------------------- turntable

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableRotatesBlocksAbove(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        BlockPos stairs = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get());
        helper.setBlock(stairs, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        power(helper, pos, true);
        helper.runAfterDelay(15, () -> helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.EAST));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.SOUTH);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableReversesWithRedstone(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        BlockPos stairs = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get());
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.REDSTONE_BLOCK);
        helper.setBlock(stairs, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        power(helper, pos, true);
        helper.runAfterDelay(15, () -> {
            helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.WEST);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableIdlesWithoutPower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        BlockPos stairs = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get());
        helper.setBlock(stairs, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(40, () -> {
            helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.NORTH);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 150)
    public static void turntableSettingChangesSpeed(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        BlockPos stairs = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get().defaultBlockState().setValue(TurntableBlock.SETTING, 1)); // 20 ticks
        helper.setBlock(stairs, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        power(helper, pos, true);
        helper.runAfterDelay(15, () -> helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockProperty(stairs, StairBlock.FACING, Direction.EAST);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void turntableEmptyHandCyclesSwitch(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get());
        Player player = helper.makeMockPlayer();
        BlockPos abs = helper.absolutePos(pos);
        for (int expected = 1; expected <= 4; expected++) {
            BlockState s = helper.getLevel().getBlockState(abs);
            InteractionResult r = s.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            helper.assertTrue(r.consumesAction(), "click handled");
            helper.assertBlockProperty(pos, TurntableBlock.SETTING, expected % 4);
        }
        helper.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void turntableRunsRecipeAfterRotations(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        BlockPos above = new BlockPos(4, 2, 4);
        floor(helper);
        addRecipe(helper.getLevel(), recipe("turn_clay", MachineRecipeKind.TURNTABLE, null, null, "minecraft:clay", "minecraft:terracotta",
                List.of(), List.of(new ItemStack(Items.CLAY_BALL)), 3, false));
        helper.setBlock(pos, MachineRegistry.TURNTABLE.get());
        helper.setBlock(above, Blocks.CLAY);
        power(helper, pos, true);
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.CLAY, above);
            TurntableBlockEntity be = (TurntableBlockEntity) helper.getBlockEntity(pos);
            helper.assertTrue(be.craftTurns() == 2, "two turns done, was " + be.craftTurns());
        });
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.TERRACOTTA, above);
            helper.assertTrue(countItems(helper, Items.CLAY_BALL, above, 3) == 1, "ejected a clay ball");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- hopper

    private static MechanicalHopperBlockEntity hopperAt(GameTestHelper helper, BlockPos pos) {
        MachineTestSupport.clean(helper);
        helper.setBlock(pos, MachineRegistry.HOPPER.get());
        return (MechanicalHopperBlockEntity) helper.getBlockEntity(pos);
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperEjectsIntoChestWithPower(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 3, 4);
        BlockPos chest = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        power(helper, hopper, true);
        helper.runAfterDelay(30, () -> {
            ChestBlockEntity c = (ChestBlockEntity) helper.getBlockEntity(chest);
            int n = 0;
            for (int i = 0; i < c.getContainerSize(); i++) {
                n += c.getItem(i).getCount();
            }
            helper.assertTrue(n == 16, "chest got all 16 cobblestone, has " + n);
            helper.assertTrue(be.getItem(0).isEmpty(), "hopper is empty");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperKeepsItemsWithoutPower(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 3, 4);
        BlockPos chest = new BlockPos(4, 2, 4);
        floor(helper);
        helper.setBlock(chest, Blocks.CHEST);
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 16, "unpowered hopper ejects nothing");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperEjectsEightItemsPerStep(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 3, 4);
        floor(helper);
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        be.setItem(5, new ItemStack(Items.COBBLESTONE, 64));
        power(helper, hopper, true);
        helper.runAfterDelay(7, () -> helper.assertTrue(be.getItem(5).getCount() == 48, "two steps of 8 after 7 ticks, left " + be.getItem(5).getCount()));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(be.getItem(5).getCount() <= 40, "keeps ejecting");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperDropsItemsIntoOpenSpace(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 4, 4);
        floor(helper);
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        power(helper, hopper, true);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(be.getItem(0).isEmpty(), "hopper emptied");
            helper.assertTrue(countItems(helper, Items.COBBLESTONE, new BlockPos(4, 2, 4), 4) == 8, "8 items on the ground, was " + countItems(helper, Items.COBBLESTONE, new BlockPos(4, 2, 4), 4));
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperBlockedByWallBelowDoesNotEject(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 3, 4);
        floor(helper);
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.STONE);
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        power(helper, hopper, true);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 8, "solid block below blocks the output");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperCollectsLooseItemsFromTop(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 2, 4);
        floor(helper);
        MechanicalHopperBlockEntity be = hopperAt(helper, hopper);
        helper.spawnItem(Items.COBBLESTONE, 4.5F, 3.5F, 4.5F);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(be.getItem(0).is(Items.COBBLESTONE), "item entity went into slot 0");
            helper.assertTrue(countItems(helper, Items.COBBLESTONE, new BlockPos(4, 3, 4), 3) == 0, "entity is gone");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void hopperAcceptsInputOnlyInFirstNineSlots(GameTestHelper helper) {
        MechanicalHopperBlockEntity be = hopperAt(helper, new BlockPos(4, 2, 4));
        ItemStack s = new ItemStack(Items.COBBLESTONE);
        for (int i = 0; i <= 8; i++) {
            helper.assertTrue(be.canPlaceItem(i, s), "slot " + i + " takes input");
        }
        for (int i = 9; i <= 18; i++) {
            helper.assertTrue(!be.canPlaceItem(i, s), "slot " + i + " refuses automation");
        }
        helper.assertTrue(be.getContainerSize() == 19, "19 slots");
        helper.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperFilterProcessesRecipeItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        floor(helper);
        addRecipe(helper.getLevel(), recipe("hop_gravel", MachineRecipeKind.HOPPER_FILTER, Ingredient.of(Items.GRAVEL),
                Ingredient.of(Items.GLASS_PANE), null, null, List.of(new ItemStack(Items.SAND)), List.of(new ItemStack(Items.FLINT)), 0, false));
        MechanicalHopperBlockEntity be = hopperAt(helper, pos);
        be.setItem(MechanicalHopperBlockEntity.FILTER_SLOT, new ItemStack(Items.GLASS_PANE));
        spawnStack(helper, new ItemStack(Items.GRAVEL, 3), 4.5, 3.2, 4.5);
        spawnStack(helper, new ItemStack(Items.DIRT, 2), 4.3, 3.2, 4.3);
        helper.runAfterDelay(40, () -> {
            int sand = 0;
            for (int i = 0; i <= 8; i++) {
                if (be.getItem(i).is(Items.SAND)) {
                    sand += be.getItem(i).getCount();
                }
            }
            helper.assertTrue(sand == 3, "3 gravel became 3 sand in the hopper, was " + sand);
            helper.assertTrue(countItems(helper, Items.FLINT, pos, 4) == 3, "3 flint fell out");
            helper.assertTrue(countItems(helper, Items.GRAVEL, pos, 4) == 0, "gravel consumed");
            helper.assertTrue(countItems(helper, Items.DIRT, pos, 4) == 2, "a real filter refuses items it does not process");
            helper.assertBlockProperty(pos, io.github.neworangecatfish.btcf.machine.block.MechanicalHopperBlock.HAS_FILTER, true);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void hopperSoulSandFilterMakesSoulsAndSwallowsXp(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        floor(helper);
        addRecipe(helper.getLevel(), recipe("hop_soul", MachineRecipeKind.HOPPER_FILTER, Ingredient.of(Items.BLAZE_POWDER),
                Ingredient.of(Items.SOUL_SAND), null, null, List.of(), List.of(new ItemStack(Items.GLOWSTONE_DUST)), 0, true));
        MechanicalHopperBlockEntity be = hopperAt(helper, pos);
        be.setItem(MechanicalHopperBlockEntity.FILTER_SLOT, new ItemStack(Items.SOUL_SAND));
        spawnStack(helper, new ItemStack(Items.BLAZE_POWDER, 2), 4.5, 3.2, 4.5);
        Vec3 abs = helper.absoluteVec(new Vec3(4.5, 3.2, 4.5));
        ExperienceOrb orb = new ExperienceOrb(helper.getLevel(), abs.x, abs.y, abs.z, 7);
        orb.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(orb);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(be.souls() == 2, "2 souls, was " + be.souls());
            helper.assertTrue(be.xp() == 7, "swallowed 7 xp, was " + be.xp());
            helper.assertTrue(countItems(helper, Items.GLOWSTONE_DUST, pos, 4) == 2, "converted items drop, was " + countItems(helper, Items.GLOWSTONE_DUST, pos, 4));
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void hopperBreaksAtEightSouls(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        MechanicalHopperBlockEntity be = hopperAt(helper, pos);
        be.addSouls(helper.getLevel(), helper.absolutePos(pos), 7);
        helper.assertBlockPresent(MachineRegistry.HOPPER.get(), pos);
        be.addSouls(helper.getLevel(), helper.absolutePos(pos), 1);
        helper.assertTrue(helper.getBlockState(pos).isAir(), "hopper overloads and breaks at 8 souls");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void hopperXpCapacityIs100(GameTestHelper helper) {
        MechanicalHopperBlockEntity be = hopperAt(helper, new BlockPos(4, 2, 4));
        helper.assertTrue(be.swallowXp(60) && be.swallowXp(40), "fills to 100");
        helper.assertTrue(!be.swallowXp(1), "refuses beyond 100");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void hopperComparatorReadsFirstEightSlots(GameTestHelper helper) {
        MechanicalHopperBlockEntity be = hopperAt(helper, new BlockPos(4, 2, 4));
        helper.assertTrue(be.comparatorSignal() == 0, "empty is 0");
        be.setItem(12, new ItemStack(Items.COBBLESTONE, 64));
        helper.assertTrue(be.comparatorSignal() == 0, "slots 8 and up are ignored");
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
        helper.assertTrue(be.comparatorSignal() == 1, "one item in slot 0 gives 1");
        for (int i = 0; i < 8; i++) {
            be.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.assertTrue(be.comparatorSignal() == 15, "full is 15");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void hopperKeepsStateInNbt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        MechanicalHopperBlockEntity be = hopperAt(helper, pos);
        be.setItem(3, new ItemStack(Items.IRON_INGOT, 5));
        be.setItem(18, new ItemStack(Items.GLASS_PANE));
        be.swallowXp(33);
        be.addSouls(helper.getLevel(), helper.absolutePos(pos), 3);
        CompoundTag tag = be.saveWithoutMetadata();
        MechanicalHopperBlockEntity copy = new MechanicalHopperBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
        copy.load(tag);
        helper.assertTrue(copy.getItem(3).is(Items.IRON_INGOT) && copy.getItem(3).getCount() == 5, "items");
        helper.assertTrue(copy.getItem(18).is(Items.GLASS_PANE), "filter");
        helper.assertTrue(copy.xp() == 33 && copy.souls() == 3, "xp and souls");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void machineMenusHaveTheRightSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        MechanicalHopperBlockEntity be = hopperAt(helper, new BlockPos(4, 2, 4));
        MachineMenu menu = MachineMenu.create(MachineMenuKind.HOPPER, 1, player.getInventory(), be);
        helper.assertTrue(menu.slots.size() == 19 + 36, "19 machine slots plus the player inventory, was " + menu.slots.size());
        helper.assertTrue(menu.getSlot(18).getMaxStackSize() == 1, "filter slot holds one");
        helper.assertTrue(menu.getSlot(0).getMaxStackSize() == 64, "storage slot holds a stack");
        MachineMenu mill = new MachineMenu(MachineRegistry.menuType(MachineMenuKind.MILLSTONE), 2, player.getInventory(), MachineMenuKind.MILLSTONE);
        helper.assertTrue(mill.slots.size() == 1 + 36 && mill.getSlot(0).getMaxStackSize() == 1, "millstone menu: one slot of 1");
        MachineMenu disp = new MachineMenu(MachineRegistry.menuType(MachineMenuKind.BLOCK_DISPENSER), 3, player.getInventory(),
                MachineMenuKind.BLOCK_DISPENSER);
        helper.assertTrue(disp.slots.size() == 16 + 36, "dispenser menu: 16 slots");
        helper.succeed();
    }

    // ---------------------------------------------------------------- block dispenser

    private static void dispenserAt(GameTestHelper helper, BlockPos pos, Direction facing) {
        MachineTestSupport.clean(helper);
        helper.setBlock(pos, MachineRegistry.BLOCK_DISPENSER.get().defaultBlockState().setValue(BlockDispenserBlock.FACING, facing));
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserPlacesBlockOnPulse(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        dispenserAt(helper, pos, Direction.EAST);
        BlockDispenserBlockEntity be = (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
        be.setItem(2, new ItemStack(Items.COBBLESTONE, 3));
        helper.runAfterDelay(10, () -> helper.assertTrue(helper.getBlockState(front).isAir(), "nothing placed without power"));
        helper.runAfterDelay(11, () -> helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, front);
            helper.assertTrue(be.getItem(2).getCount() == 2, "one item used, left " + be.getItem(2).getCount());
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserPlacesOnlyOneBlockPerPulse(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        dispenserAt(helper, pos, Direction.EAST);
        BlockDispenserBlockEntity be = (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 2, "held power gives one block only, left " + be.getItem(0).getCount());
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void blockDispenserCyclesThroughSlots(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        dispenserAt(helper, pos, Direction.EAST);
        BlockDispenserBlockEntity be = (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
        be.setItem(1, new ItemStack(Items.OAK_PLANKS, 1));
        BlockPos front = new BlockPos(3, 1, 4);
        BlockPos redstone = new BlockPos(2, 1, 3);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(15, () -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, front);
            helper.setBlock(redstone, Blocks.AIR);
            helper.setBlock(front, Blocks.AIR);
        });
        helper.runAfterDelay(30, () -> helper.setBlock(redstone, Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(50, () -> {
            helper.assertBlockPresent(Blocks.OAK_PLANKS, front);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserDoesNotPlaceIntoSolidBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        dispenserAt(helper, pos, Direction.EAST);
        BlockDispenserBlockEntity be = (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 3 && helper.getBlockState(new BlockPos(3, 1, 4)).is(Blocks.STONE), "blocked by stone");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserCollectsItemsAndBlocksWhenPowerDrops(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        BlockPos redstone = new BlockPos(2, 1, 3);
        floor(helper);
        dispenserAt(helper, pos, Direction.EAST);
        BlockDispenserBlockEntity be = (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(15, () -> {
            spawnStack(helper, new ItemStack(Items.APPLE, 2), 3.5, 1.2, 4.5);
            helper.setBlock(redstone, Blocks.AIR);
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(be.getItem(0).is(Items.APPLE) && be.getItem(0).getCount() == 2, "item entities are taken in");
            helper.setBlock(front, Blocks.DIRT);
            helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(50, () -> helper.setBlock(redstone, Blocks.AIR));
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(helper.getBlockState(front).isAir(), "collectable dirt removed");
            boolean hasDirt = false;
            for (int i = 0; i < be.getContainerSize(); i++) {
                hasDirt |= be.getItem(i).is(Items.DIRT);
            }
            helper.assertTrue(hasDirt, "dirt is in the inventory");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- detector, lens, buddy, light

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void detectorSeesBlockInFront(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.EAST));
        helper.setBlock(front, Blocks.STONE);
        helper.runAfterDelay(12, () -> {
            helper.assertBlockProperty(pos, DetectorBlock.ON, true);
            BlockState s = helper.getBlockState(pos);
            helper.assertTrue(s.getSignal(helper.getLevel(), helper.absolutePos(pos), Direction.WEST) == 15, "gives redstone power 15");
            helper.setBlock(front, Blocks.AIR);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(pos, DetectorBlock.ON, false);
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), front);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void detectorFeelsEntityInAir(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.EAST));
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), front);
            helper.assertBlockProperty(pos, DetectorBlock.ON, false);
            Pig pig = helper.spawn(EntityType.PIG, front);
            pig.setNoAi(true);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(pos, DetectorBlock.ON, true);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void detectorFacingUpSeesRain(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.UP));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(helper.getBlockState(pos).getValue(DetectorBlock.FACING) == Direction.UP, "faces up");
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), pos.above());
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void detectorRemovesItsLogicBlockWhenBroken(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.EAST));
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), front);
            helper.setBlock(pos, Blocks.AIR);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(helper.getBlockState(front).isAir(), "logic block removed with its detector");
            helper.succeed();
        });
    }

    @GameTest(template = HALL, timeoutTicks = 150)
    public static void lensBeamLightsDetectorAtADistance(GameTestHelper helper) {
        BlockPos lens = new BlockPos(1, 1, 1);
        BlockPos source = new BlockPos(1, 1, 0);
        BlockPos detector = new BlockPos(1, 1, 20);
        helper.setBlock(lens, MachineRegistry.LENS.get().defaultBlockState().setValue(LensBlock.FACING, Direction.SOUTH));
        helper.setBlock(detector, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(lens, LensBlock.LIT, false);
            helper.assertBlockProperty(detector, DetectorBlock.ON, false);
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), new BlockPos(1, 1, 10));
            helper.setBlock(source, Blocks.GLOWSTONE);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(lens, LensBlock.LIT, true);
            helper.assertBlockProperty(new BlockPos(1, 1, 10), DetectorLogicBlock.LIT, true);
            helper.assertBlockProperty(detector, DetectorBlock.ON, true);
            helper.setBlock(source, Blocks.AIR);
        });
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(lens, LensBlock.LIT, false);
            helper.assertBlockProperty(detector, DetectorBlock.ON, false);
            helper.succeed();
        });
    }

    @GameTest(template = HALL, timeoutTicks = 100)
    public static void lensBeamReaches128BlocksAndNoFurther(GameTestHelper helper) {
        BlockPos lens = new BlockPos(1, 1, 1);
        helper.setBlock(lens, MachineRegistry.LENS.get().defaultBlockState().setValue(LensBlock.FACING, Direction.SOUTH));
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(MachineRegistry.DETECTOR_LOGIC.get(), new BlockPos(1, 1, 1 + 128));
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1 + 129)).isAir(), "beam range is 128");
            helper.setBlock(lens, Blocks.AIR);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1 + 128)).isAir(), "beam goes with the lens");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void lensFacingDetectorIsALightSensor(GameTestHelper helper) {
        BlockPos lens = new BlockPos(2, 1, 4);
        BlockPos detector = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(lens, MachineRegistry.LENS.get().defaultBlockState().setValue(LensBlock.FACING, Direction.EAST));
        helper.setBlock(detector, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(1, 1, 4), Blocks.GLOWSTONE);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(lens, LensBlock.LIT, true);
            helper.assertBlockProperty(detector, DetectorBlock.ON, true);
            helper.assertTrue(helper.getBlockState(detector).getBlock().getAnalogOutputSignal(helper.getBlockState(detector), helper.getLevel(),
                    helper.absolutePos(detector)) >= 8, "comparator reads the light behind the lens");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void buddyBlockPulsesWhenNeighbourChanges(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.BUDDY_BLOCK.get().defaultBlockState().setValue(BuddyBlock.FACING, Direction.EAST));
        helper.runAfterDelay(10, () -> {
            helper.assertBlockProperty(pos, BuddyBlock.ON, false);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.STONE);
        });
        helper.runAfterDelay(13, () -> {
            helper.assertBlockProperty(pos, BuddyBlock.ON, true);
            BlockState s = helper.getBlockState(pos);
            helper.assertTrue(s.getSignal(helper.getLevel(), helper.absolutePos(pos), Direction.WEST) == 15, "power leaves through the front");
            helper.assertTrue(s.getSignal(helper.getLevel(), helper.absolutePos(pos), Direction.EAST) == 0, "no power through the back");
        });
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(pos, BuddyBlock.ON, false);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void buddyBlockPowersARedstoneLampInFront(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos lamp = new BlockPos(3, 1, 4);
        floor(helper);
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        helper.setBlock(pos, MachineRegistry.BUDDY_BLOCK.get().defaultBlockState().setValue(BuddyBlock.FACING, Direction.EAST));
        helper.runAfterDelay(8, () -> helper.setBlock(new BlockPos(2, 1, 3), Blocks.STONE));
        helper.runAfterDelay(12, () -> helper.assertBlockProperty(lamp, net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        helper.runAfterDelay(40, () -> {
            helper.assertBlockProperty(lamp, net.minecraft.world.level.block.RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void lightBlockFollowsRedstone(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.LIGHT_BLOCK.get());
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(8, () -> {
            helper.assertBlockProperty(pos, LightBlock.LIT, true);
            helper.assertTrue(helper.getBlockState(pos).getLightEmission() == 15, "emits light 15");
            helper.setBlock(new BlockPos(3, 1, 4), Blocks.AIR);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertBlockProperty(pos, LightBlock.LIT, false);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- piston packing

    /** Closed pocket at (4,1,4): walls on all sides but the north one (the floor at y=0 is stone). Piston at (4,1,2), head cell (4,1,3). */
    private static void packingPocket(GameTestHelper helper) {
        floor(helper);
        for (BlockPos wall : new BlockPos[] {new BlockPos(3, 1, 4), new BlockPos(5, 1, 4), new BlockPos(4, 2, 4), new BlockPos(4, 1, 5)}) {
            helper.setBlock(wall, Blocks.STONE);
        }
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void pistonPacksNineIronIngotsIntoABlock(GameTestHelper helper) {
        BlockPos piston = new BlockPos(4, 1, 2);
        BlockPos pocket = new BlockPos(4, 1, 4);
        packingPocket(helper);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.SOUTH));
        spawnStack(helper, new ItemStack(Items.IRON_INGOT, 5), 4.5, 1.1, 4.5);
        spawnStack(helper, new ItemStack(Items.IRON_INGOT, 5), 4.5, 1.1, 4.5);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(Blocks.IRON_BLOCK, pocket);
            helper.assertTrue(countItems(helper, Items.IRON_INGOT, pocket, 4) == 1, "9 of 10 ingots used, 1 left, was " + countItems(helper, Items.IRON_INGOT, pocket, 4));
            helper.assertTrue(helper.getBlockState(piston).getValue(PistonBaseBlock.EXTENDED), "piston extended normally");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void pistonDoesNotPackTooFewItems(GameTestHelper helper) {
        BlockPos piston = new BlockPos(4, 1, 2);
        BlockPos pocket = new BlockPos(4, 1, 4);
        packingPocket(helper);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.SOUTH));
        spawnStack(helper, new ItemStack(Items.IRON_INGOT, 8), 4.5, 1.1, 4.5);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(helper.getBlockState(pocket).isAir(), "8 ingots are not enough");
            helper.assertTrue(countItems(helper, Items.IRON_INGOT, pocket, 2) == 8, "ingots untouched");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void packingNeedsAnEnclosedPocket(GameTestHelper helper) {
        BlockPos pocket = new BlockPos(4, 1, 4);
        floor(helper);
        spawnStack(helper, new ItemStack(Items.IRON_INGOT, 9), 4.5, 1.1, 4.5);
        BlockPos abs = helper.absolutePos(pocket);
        helper.assertTrue(!io.github.neworangecatfish.btcf.machine.PistonPacking.tryPack(helper.getLevel(), abs, Direction.SOUTH),
                "open pocket does not pack");
        for (BlockPos wall : new BlockPos[] {new BlockPos(3, 1, 4), new BlockPos(5, 1, 4), new BlockPos(4, 2, 4)}) {
            helper.setBlock(wall, Blocks.STONE);
        }
        helper.assertTrue(!io.github.neworangecatfish.btcf.machine.PistonPacking.tryPack(helper.getLevel(), abs, Direction.SOUTH),
                "one open side (south) is still open");
        helper.setBlock(new BlockPos(4, 1, 5), Blocks.STONE);
        helper.assertTrue(io.github.neworangecatfish.btcf.machine.PistonPacking.tryPack(helper.getLevel(), abs, Direction.SOUTH),
                "closed on five sides, the piston side stays open");
        helper.assertBlockPresent(Blocks.IRON_BLOCK, pocket);
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void packingNeedsAnEmptyPocket(GameTestHelper helper) {
        BlockPos pocket = new BlockPos(4, 1, 4);
        packingPocket(helper);
        helper.setBlock(pocket, Blocks.GLASS);
        helper.assertTrue(!io.github.neworangecatfish.btcf.machine.PistonPacking.tryPack(helper.getLevel(), helper.absolutePos(pocket), Direction.SOUTH),
                "a filled pocket packs nothing");
        helper.succeed();
    }

    // ---------------------------------------------------------------- power contract

    @GameTest(template = ROOM)
    public static void powerContractAcceptedFaces(GameTestHelper helper) {
        var mill = MachineRegistry.MILLSTONE.get();
        var d = mill.defaultBlockState();
        helper.assertTrue(mill.canInputAxlePowerFrom(d, Direction.UP) && mill.canInputAxlePowerFrom(d, Direction.DOWN)
                && !mill.canInputAxlePowerFrom(d, Direction.NORTH), "millstone: up and down only");
        var table = MachineRegistry.TURNTABLE.get();
        helper.assertTrue(table.canInputAxlePowerFrom(table.defaultBlockState(), Direction.DOWN)
                && !table.canInputAxlePowerFrom(table.defaultBlockState(), Direction.UP), "turntable: down only");
        var hop = MachineRegistry.HOPPER.get();
        helper.assertTrue(hop.canInputAxlePowerFrom(hop.defaultBlockState(), Direction.WEST)
                && !hop.canInputAxlePowerFrom(hop.defaultBlockState(), Direction.DOWN), "hopper: horizontal sides only");
        var saw = MachineRegistry.SAW.get();
        BlockState sawNorth = saw.defaultBlockState().setValue(SawBlock.FACING, Direction.NORTH);
        helper.assertTrue(saw.canInputAxlePowerFrom(sawNorth, Direction.SOUTH) && !saw.canInputAxlePowerFrom(sawNorth, Direction.NORTH),
                "saw: any side but the blade side");
        helper.succeed();
    }
}
