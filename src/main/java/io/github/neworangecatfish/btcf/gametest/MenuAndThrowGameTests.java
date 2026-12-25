package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.canvas.CanvasRegistry;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.locator.PileFlight;
import io.github.neworangecatfish.btcf.locator.PileTracers;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Container screens by their server side (open by right click, shift click both ways, nothing gained or lost), wheat
 * seeds, the two things a vanilla dispenser throws, the canvas pictures and the fortress-bounds achievement.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MenuAndThrowGameTests {

    private static void use(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        BlockPos at = h.absolutePos(rel);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static int count(AbstractContainerMenu menu, Item item, int from, int to) {
        int n = 0;
        for (int i = from; i < to; i++) if (menu.slots.get(i).getItem().is(item)) n += menu.slots.get(i).getItem().getCount();
        return n;
    }

    private static int slotOf(AbstractContainerMenu menu, Item item, int from, int to) {
        for (int i = from; i < to; i++) if (menu.slots.get(i).getItem().is(item)) return i;
        return -1;
    }

    /** Shift clicks the stack in from the player's inventory and back out; the total never changes. */
    private static void inAndOut(GameTestHelper h, ServerPlayer p, AbstractContainerMenu menu, Item item, int inside) {
        int all = menu.slots.size();
        int total = count(menu, item, 0, all);
        menu.quickMoveStack(p, slotOf(menu, item, inside, all));
        h.assertTrue(count(menu, item, 0, inside) == total && count(menu, item, inside, all) == 0,
                item + " went in: " + count(menu, item, 0, inside) + " of " + total);
        menu.quickMoveStack(p, slotOf(menu, item, 0, inside));
        h.assertTrue(count(menu, item, 0, inside) == 0 && count(menu, item, inside, all) == total,
                item + " came back: " + count(menu, item, inside, all) + " of " + total);
    }

    /** Shift click of something the block does not take leaves it in the inventory. */
    private static void refused(GameTestHelper h, ServerPlayer p, AbstractContainerMenu menu, Item item, int inside) {
        int all = menu.slots.size();
        int total = count(menu, item, 0, all);
        menu.quickMoveStack(p, slotOf(menu, item, inside, all));
        h.assertTrue(count(menu, item, 0, inside) == 0 && count(menu, item, inside, all) == total, item + " is refused");
    }

    @GameTest(template = "arena", batch = "menu_pulley")
    public static void pulleyScreenTakesRopeOnly(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at, PowerRegistry.PULLEY.get());
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        p.getInventory().setItem(9, new ItemStack(PowerRegistry.ROPE_ITEM.get(), 40));
        p.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 5));
        use(h, p, at);
        AbstractContainerMenu menu = p.containerMenu;
        h.assertTrue(menu instanceof io.github.neworangecatfish.btcf.power.PulleyMenu, "right click opens the pulley: " + menu);
        h.assertTrue(menu.slots.size() == 4 + 36, "4 rope slots");
        refused(h, p, menu, Items.COBBLESTONE, 4);
        inAndOut(h, p, menu, PowerRegistry.ROPE_ITEM.get(), 4);
        p.closeContainer();
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "menu_vessel")
    public static void cauldronAndCrucibleScreensMoveStacksBothWays(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        int z = 2;
        for (var block : List.of(HeatRegistry.CAULDRON.get(), HeatRegistry.CRUCIBLE.get())) {
            BlockPos at = new BlockPos(3, 2, z += 2);
            h.setBlock(at, block);
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(Items.IRON_NUGGET, 33));
            use(h, p, at);
            AbstractContainerMenu menu = p.containerMenu;
            h.assertTrue(menu instanceof io.github.neworangecatfish.btcf.heat.menu.VesselMenu v
                    && v.isCrucible() == (block == HeatRegistry.CRUCIBLE.get()), "right click opens " + block + ": " + menu);
            h.assertTrue(menu.slots.size() == 9 + 36, "a 3 by 3 grid");
            inAndOut(h, p, menu, Items.IRON_NUGGET, 9);
            p.closeContainer();
        }
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "menu_oven")
    public static void ovenScreenMovesFoodBothWaysAndKeepsTheResultSlot(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, HeatRegistry.OVEN.get());
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        p.getInventory().setItem(9, new ItemStack(Items.BEEF, 3));
        use(h, p, at);
        AbstractContainerMenu menu = p.containerMenu;
        h.assertTrue(menu instanceof io.github.neworangecatfish.btcf.heat.menu.OvenMenu, "right click opens the oven: " + menu);
        inAndOut(h, p, menu, Items.BEEF, 3);
        h.assertTrue(!menu.slots.get(2).mayPlace(new ItemStack(Items.BEEF)), "nothing goes into the result slot by hand");
        h.assertTrue(menu.slots.get(1).mayPlace(new ItemStack(Items.OAK_PLANKS)), "planks go into the fuel slot");
        h.assertTrue(!menu.slots.get(1).mayPlace(new ItemStack(BtcfItems.get("wicker_pane"))), "half made wicker does not");
        p.closeContainer();
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "wheat_seeds")
    public static void wheatSeedsPlantTheBtwCropOnFarmland(GameTestHelper h) {
        BlockPos soil = new BlockPos(3, 1, 3);
        h.setBlock(soil.below(), Blocks.STONE); // BTW farmland with nothing under it falls back to dirt
        h.setBlock(soil, BtcfBlocks.get("farmland"));
        ServerPlayer p = join(h, new BlockPos(3, 2, 1));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BtcfItems.get("wheat_seeds"), 2));
        use(h, p, soil);
        h.assertBlockPresent(BtcfBlocks.get("wheat_crop"), soil.above());
        h.assertTrue(p.getMainHandItem().getCount() == 1, "one seed used");
        succeed(h, p);
    }

    private static <T extends Entity> List<T> thrown(GameTestHelper h, Class<T> type) {
        return h.getLevel().getEntitiesOfClass(type, new AABB(h.absolutePos(new BlockPos(3, 3, 3))).inflate(6));
    }

    private static void dispense(GameTestHelper h, BlockPos at, ItemStack stack) {
        h.setBlock(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        ((DispenserBlockEntity) h.getBlockEntity(at)).setItem(0, stack);
        h.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
    }

    @GameTest(template = "arena", batch = "disp_throw", timeoutTicks = 60)
    public static void aVanillaDispenserThrowsSoulUrnsAndUnlitDynamite(GameTestHelper h) {
        dispense(h, new BlockPos(1, 3, 1), new ItemStack(EndgameRegistry.soulUrn(), 2));
        dispense(h, new BlockPos(5, 3, 1), new ItemStack(EndgameRegistry.dynamite(), 2));
        h.runAfterDelay(6, () -> {
            List<UrnEntity> urns = thrown(h, UrnEntity.class);
            List<DynamiteEntity> sticks = thrown(h, DynamiteEntity.class);
            h.assertTrue(urns.size() == 1, "one urn in flight, got " + urns.size());
            h.assertTrue(sticks.size() == 1, "one stick in flight, got " + sticks.size());
            h.assertTrue(sticks.get(0).getDeltaMovement().z > 0, "thrown out of the front");
            for (int x : new int[]{1, 5}) {
                ItemStack left = ((DispenserBlockEntity) h.getBlockEntity(new BlockPos(x, 3, 1))).getItem(0);
                h.assertTrue(left.getCount() == 1, "one used, " + left);
            }
            urns.forEach(Entity::discard);
            sticks.forEach(Entity::discard);
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "canvas_art")
    public static void theCanvasHasBtwsTenPicturesAtTheirSizes(GameTestHelper h) {
        String[] want = {"icarus 64x64", "dagon 64x64", "pentacle 64x64", "dragon 64x64", "tree_of_life 64x96",
                "magician 48x96", "hanged_man 48x96", "death 48x96", "fool 48x96", "isle_of_dead 96x48"};
        List<String> got = CanvasRegistry.PICTURES.stream()
                .map(o -> o.getId().getPath() + " " + o.get().getWidth() + "x" + o.get().getHeight()).toList();
        h.assertTrue(got.equals(List.of(want)), "pictures " + got);
        h.succeed();
    }

    /** The trail of a soul sand pile, once it is inside a fortress box, tells the players around it. */
    @GameTest(template = "arena", batch = "fortress_bounds", timeoutTicks = 60)
    public static void aSoulTrailInsideAFortressBoxEarnsTheBoundsAchievement(GameTestHelper h) {
        String id = "btcf:iron_age/locate_fortress_bounds_with_pile";
        ServerPlayer p = join(h, new BlockPos(3, 1, 3));
        PathPlayers.unlock(h, p, id);
        double x = p.getX(), y = p.getY() + 2.0, z = p.getZ();
        BlockPos at = BlockPos.containing(x, y, z);
        BoundingBox box = new BoundingBox(at.getX() - 4, at.getY() - 4, at.getZ() - 4, at.getX() + 4, at.getY() + 4, at.getZ() + 4);
        PileTracers.add(h.getLevel(), PileFlight.soulSand(x, y, z, x + 100, z), 0, true, box);
        h.succeedWhen(() -> {
            PathPlayers.expect(h, p, id);
            PathPlayers.leave(p);
        });
    }
    @GameTest(template = "arena", batch = "menu_dispenser")
    public static void theDispenserScreenIsToldWhichSlotGoesOutNext(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, io.github.neworangecatfish.btcf.machine.MachineRegistry.BLOCK_DISPENSER.get().defaultBlockState());
        var dispenser = (io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity) h.getBlockEntity(pos);
        ServerPlayer p = PathPlayers.join(h, new BlockPos(3, 1, 1));
        var menu = (io.github.neworangecatfish.btcf.machine.menu.MachineMenu) dispenser.createMenu(1, p.getInventory(), p);
        h.assertTrue(menu.nextSlot() == 0, "empty: the first slot, got " + menu.nextSlot());
        dispenser.setItem(2, new ItemStack(Items.COBBLESTONE));
        dispenser.setItem(5, new ItemStack(Items.DIRT));
        h.assertTrue(menu.nextSlot() == 2, "the first full slot, got " + menu.nextSlot());
        dispenser.setItem(2, ItemStack.EMPTY);
        dispenser.advancePast(2);
        h.assertTrue(menu.nextSlot() == 5, "the next full slot after one went out, got " + menu.nextSlot());
        PathPlayers.succeed(h, p);
    }

}
