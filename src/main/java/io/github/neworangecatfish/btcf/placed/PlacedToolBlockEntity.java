package io.github.neworangecatfish.btcf.placed;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The tool stuck in a placed tool block (BTW PlacedToolTileEntity, read). Sent to the client for drawing. */
public class PlacedToolBlockEntity extends BlockEntity {
    private ItemStack tool = ItemStack.EMPTY;

    public PlacedToolBlockEntity(BlockPos pos, BlockState state) {
        super(PlacedRegistry.PLACED_TOOL_BE.get(), pos, state);
    }

    public ItemStack tool() {
        return tool;
    }

    public void setTool(ItemStack stack) {
        tool = stack.copy();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Takes the tool out (the block is not changed). */
    public ItemStack takeTool() {
        ItemStack out = tool;
        tool = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!tool.isEmpty()) {
            tag.put("tool", tool.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tool = tag.contains("tool") ? ItemStack.of(tag.getCompound("tool")) : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) load(pkt.getTag());
    }
}
