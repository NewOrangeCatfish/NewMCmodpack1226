package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The soulforge's block entity (BTW calls it the anvil tile entity, "fcAnvil"). It keeps one bit per cell of the 4x4
 * grid: a set bit means that cell held a mould item. When the menu opens, set cells get a mould item and the bits
 * are cleared; when the block is broken, one mould item drops per set bit. (read: AnvilTileEntity, SoulforgeContainer,
 * SoulforgeBlock. In BTW CE 3.1.1 nothing sets the bits any more, so this is a legacy path kept for old worlds.)
 */
public class SoulforgeBlockEntity extends BlockEntity {
    private int mouldMask;

    public SoulforgeBlockEntity(BlockPos pos, BlockState state) {
        super(HeatRegistry.SOULFORGE_BE.get(), pos, state);
    }

    public int mouldMask() { return mouldMask; }

    public boolean hasMould(int cell) { return (mouldMask & (1 << cell)) != 0; }

    public void setMould(int cell) { mouldMask |= 1 << cell; setChanged(); }

    public void clearMoulds() { mouldMask = 0; setChanged(); }

    /** The mould item, or air when no mould item is registered (yet). */
    public static Item mouldItem() {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "mould"));
        return i == null ? Items.AIR : i;
    }

    /** Drops one mould per set bit and clears the mask. */
    public void ejectMoulds(Level level, BlockPos pos) {
        Item mould = mouldItem();
        if (mould != Items.AIR) {
            for (int i = 0; i < 16; i++) {
                if (hasMould(i)) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(mould));
            }
        }
        mouldMask = 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("MouldContents", mouldMask);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        mouldMask = tag.getInt("MouldContents");
    }
}
