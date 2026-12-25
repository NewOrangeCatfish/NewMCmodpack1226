package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.nightmare.HellforgeBlock;
import io.github.neworangecatfish.btcf.nightmare.HellforgeBlockEntity;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareChestBlockEntity;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipes;
import io.github.neworangecatfish.btcf.nightmare.SteelLockerMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode's Blood Chest, Steel Locker and Hellforge. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareStorageGameTests {

    @GameTest(template = "empty", batch = "nmStorageChests")
    public static void chestsHoldTheirSlotsAndSpillThem(GameTestHelper helper) {
        Player p = helper.makeMockPlayer();
        BlockPos blood = new BlockPos(0, 2, 0);
        BlockPos locker = new BlockPos(2, 2, 0);
        helper.setBlock(blood, NightmareBlocks.BLOOD_CHEST.get());
        helper.setBlock(locker, NightmareBlocks.STEEL_LOCKER.get());
        NightmareChestBlockEntity a = (NightmareChestBlockEntity) helper.getBlockEntity(blood);
        NightmareChestBlockEntity b = (NightmareChestBlockEntity) helper.getBlockEntity(locker);
        helper.assertTrue(a.getContainerSize() == 54 && b.getContainerSize() == 133, "54 and 133 slots");
        helper.assertTrue(a.createMenu(1, p.getInventory(), p) instanceof ChestMenu, "the blood chest opens as a six row chest");
        var menu = b.createMenu(2, p.getInventory(), p);
        helper.assertTrue(menu instanceof SteelLockerMenu && menu.slots.size() == 133 + 36, "the locker has its own screen");

        p.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
        menu.quickMoveStack(p, 133); // first slot of the player's inventory
        helper.assertTrue(b.getItem(0).getCount() == 5 && p.getInventory().getItem(9).isEmpty(), "shift click puts it away, once");

        b.setItem(132, new ItemStack(Items.DIAMOND, 3));
        var saved = b.saveWithoutMetadata();
        b.clearContent();
        b.load(saved);
        helper.assertTrue(b.getItem(132).getCount() == 3, "the last slot is saved");

        helper.setBlock(locker, Blocks.AIR);
        AABB around = new AABB(helper.absolutePos(locker)).inflate(3);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around);
        int diamonds = drops.stream().filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
        helper.assertTrue(diamonds == 3, "breaking it spills the contents once, got " + diamonds);
        drops.forEach(ItemEntity::discard);

        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(blood);
        var state = helper.getBlockState(blood);
        var wrong = Block.getDrops(state, level, at, null, null, new ItemStack(Items.IRON_PICKAXE));
        var right = Block.getDrops(state, level, at, null, null, new ItemStack(Items.IRON_AXE));
        helper.assertTrue(right.size() == 1 && right.get(0).is(NightmareBlocks.BLOOD_CHEST_ITEM.get()), "an iron axe takes it whole");
        helper.assertTrue(wrong.stream().noneMatch(s -> s.is(NightmareBlocks.BLOOD_CHEST_ITEM.get()))
                && wrong.stream().anyMatch(s -> s.is(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "saw_dust")))), "anything else breaks it apart: " + wrong);
        helper.setBlock(blood, Blocks.AIR);

        var on = NightmareRecipeSwap.visibleRecipes(true).stream().map(r -> r.getId().toString()).toList();
        var off = NightmareRecipeSwap.visibleRecipes(false).stream().map(r -> r.getId().toString()).toList();
        for (String id : new String[] {"blood_chest", "steel_locker", "hellforge", "ender_chest", "steel_bunch", "steel_nuggets_from_bunch"}) {
            helper.assertTrue(on.contains("btcf:nightmare_" + id) && !off.contains("btcf:nightmare_" + id), "Nightmare-only recipe " + id);
        }
        helper.assertTrue(off.contains("minecraft:ender_chest") && !on.contains("minecraft:ender_chest"), "the ender chest needs a blood chest");
        var melted = NightmareRecipes.find(List.of(new ItemStack(NightmareBlocks.STEEL_LOCKER_ITEM.get())));
        helper.assertTrue(melted.isPresent(), "the crucible takes the locker back");
        helper.assertTrue(NightmareItems.STEEL_BUNCH.get() != Items.AIR, "steel bunch exists");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmStorageForge")
    public static void hellforgeSmeltsFasterWithFuelAndFillsTheChest(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = new BlockPos(1, 2, 1);
        BlockPos below = at.below();
        BlockPos left = at.relative(Direction.NORTH.getClockWise());
        helper.setBlock(below, Blocks.BARREL);
        helper.setBlock(at, NightmareBlocks.HELLFORGE.get().defaultBlockState().setValue(HellforgeBlock.FACING, Direction.NORTH));
        helper.setBlock(left, Blocks.CHEST);
        HellforgeBlockEntity forge = (HellforgeBlockEntity) helper.getBlockEntity(at);

        helper.assertTrue(HellforgeBlockEntity.cookTime(200, 0) == 400, "no fuel: half speed");
        helper.assertTrue(HellforgeBlockEntity.cookTime(200, 66000) == 33, "a full store: six times");
        helper.assertTrue(HellforgeBlockEntity.cookTime(200, 11000) == 200, "a sixth: the normal time");

        Player p = helper.makeMockPlayer();
        ItemStack netherrack = new ItemStack(Items.NETHERRACK, 64);
        p.setItemInHand(InteractionHand.MAIN_HAND, netherrack);
        helper.assertTrue(forge.click(p, InteractionHand.MAIN_HAND, false), "fuel goes in below");
        helper.assertTrue(forge.fuel() == 40 * 1600 && netherrack.getCount() == 24, "as much as fits: " + forge.fuel());
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, beef);
        helper.assertTrue(forge.click(p, InteractionHand.MAIN_HAND, true) && beef.getCount() == 1, "one beef goes in above");

        var barrel = (net.minecraft.world.level.block.entity.BarrelBlockEntity) helper.getBlockEntity(below);
        forge.setFuel(30000);
        barrel.setItem(0, new ItemStack(Items.NETHERRACK, 2));
        var chest = (ChestBlockEntity) helper.getBlockEntity(left);
        int ticks = 0;
        while (chest.getItem(0).isEmpty() && ticks < 500) {
            forge.tickOnce(level);
            ticks++;
        }
        helper.assertTrue(chest.getItem(0).is(Items.COOKED_BEEF) && forge.isEmpty(), "the steak is in the chest on its left after " + ticks);
        helper.assertTrue(barrel.getItem(0).getCount() == 1, "one netherrack was taken from underneath");
        helper.assertTrue(forge.fuel() > 30000 - ticks && forge.fuel() < 30000 + 1600 + 1, "and added once: " + forge.fuel());

        // a vanilla hopper cannot reach it
        ItemStack rest = HopperBlockEntity.addItem(null, forge, new ItemStack(Items.BEEF), Direction.UP);
        helper.assertTrue(rest.getCount() == 1 && forge.isEmpty(), "no vanilla hopper input");
        helper.setBlock(at, Blocks.AIR);
        helper.setBlock(left, Blocks.AIR);
        helper.setBlock(below, Blocks.AIR);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(at)).inflate(3)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmEclipseBow")
    public static void eclipseBowShootsThreeMagicArrows(GameTestHelper helper) {
        var level = helper.getLevel();
        Player p = helper.makeMockPlayer();
        p.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        ItemStack bow = new ItemStack(NightmareItems.ECLIPSE_BOW.get());
        ItemStack magic = new ItemStack(NightmareItems.MAGIC_ARROW.get(), 5);
        p.setItemInHand(InteractionHand.MAIN_HAND, bow);
        p.getInventory().setItem(1, magic);
        helper.assertTrue(p.getProjectile(bow).getItem() == magic.getItem(), "the eclipse bow takes magic arrows");
        helper.assertTrue(p.getProjectile(new ItemStack(Items.BOW)).getItem() != magic.getItem(), "a plain bow does not");

        AABB around = p.getBoundingBox().inflate(8);
        // half a second is a full draw with this bow
        bow.getItem().releaseUsing(bow, level, p, bow.getUseDuration() - 10);
        var shot = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, around);
        helper.assertTrue(shot.size() == 3, "three arrows, got " + shot.size());
        double speed = shot.get(0).getDeltaMovement().length();
        helper.assertTrue(speed > 3.8 && speed < 4.2, "full draw speed " + speed);
        helper.assertTrue(magic.getCount() == 2 && bow.getDamageValue() == 1, "three arrows used, one wear: " + magic.getCount());
        shot.forEach(net.minecraft.world.entity.Entity::discard);

        bow.getItem().releaseUsing(bow, level, p, bow.getUseDuration() - 10);
        var last = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, around);
        helper.assertTrue(last.size() == 2 && p.getInventory().getItem(1).isEmpty(), "two left give two arrows, got " + last.size());
        last.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }
}
