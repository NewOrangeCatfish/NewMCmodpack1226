package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A burning torch as an item, by BTW's rules (new code from FiniteBurningTorchBlockItem and InfiniteBurningTorchBlockItem,
 * read). A crude torch that was taken down carries the time at which it goes out, and it runs out in the inventory too; water
 * over the player's eyes or, now and then, rain puts it out and it is gone. A lasting torch under water becomes the unlit one.
 * A dropped torch goes out the same way (BTW 3.1.0). Creative players keep their torches.
 */
public class BurningTorchItem extends StandingAndWallBlockItem {
    /** BTW: the chance per tick that rain puts out a carried crude torch. */
    public static final float RAIN_CHANCE = 0.0025F;

    private final boolean crude;

    public BurningTorchItem(Block standing, Block wall, Item.Properties props, boolean crude) {
        super(standing, wall, props, Direction.DOWN);
        this.crude = crude;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || stack.isEmpty() || !(holder instanceof Player player) || player.getAbilities().instabuild) return;
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        boolean drowned = level.getFluidState(eyes).is(FluidTags.WATER);
        if (crude) {
            if (!stack.hasTag() || !stack.getTag().contains(FiniteTorch.OUT_TIME)) return;
            if (!spent(stack, level) && !drowned && !(level.isRainingAt(eyes) && level.random.nextFloat() <= RAIN_CHANCE)) return;
            stack.shrink(1); // BTW takes one torch a tick, so a spent stack is gone in a moment
        } else {
            if (!drowned) return;
            // the slot number is counted inside one part of the inventory (main, armour, off hand), so find the stack itself
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (inventory.getItem(i) == stack) {
                    inventory.setItem(i, unlit(stack));
                    break;
                }
            }
        }
        hiss(level, player.blockPosition());
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide || entity.isRemoved()) return false;
        boolean wet = entity.isInWater();
        if (crude) {
            boolean spent = stack.hasTag() && stack.getTag().contains(FiniteTorch.OUT_TIME) && spent(stack, level);
            if (!spent && !wet && !(level.isRainingAt(entity.blockPosition()) && level.random.nextFloat() <= RAIN_CHANCE)) return false;
            hiss(level, entity.blockPosition());
            entity.discard();
            return true;
        }
        if (!wet) return false;
        hiss(level, entity.blockPosition());
        entity.setItem(unlit(stack));
        return false;
    }

    private static boolean spent(ItemStack stack, Level level) {
        long left = stack.getTag().getLong(FiniteTorch.OUT_TIME) - FiniteTorch.clock(level);
        return left <= 0 || left > FiniteTorch.BURN_TICKS;
    }

    private static ItemStack unlit(ItemStack burning) {
        return new ItemStack(BtcfBlocks.get("infinite_unlit_torch"), burning.getCount());
    }

    private static void hiss(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
    }
}
