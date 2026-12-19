package io.github.neworangecatfish.btcf.placedtool;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The tool that hangs in a {@code btcf:placed_tool} block (BTW PlacedToolTileEntity), the side it is stuck to and its
 * turn on a floor or ceiling. The orientation lives here (not in block state properties) so the block keeps the
 * single generated block state.
 */
public class PlacedToolBlockEntity extends BlockEntity {
    private ItemStack tool = ItemStack.EMPTY;
    private Direction attached = Direction.DOWN;
    private int turn;

    public PlacedToolBlockEntity(BlockPos pos, BlockState state) {
        super(PlacedToolRegistry.BE.get(), pos, state);
    }

    public ItemStack tool() {
        return tool;
    }

    /** The side of this block the tool is stuck to; the support block is on that side. */
    public Direction attached() {
        return attached;
    }

    /** Quarter turns around the tool's own axis, from the direction the player looked (floor and ceiling use it). */
    public int turn() {
        return turn;
    }

    public void setup(ItemStack tool, Direction attached, int turn) {
        this.tool = tool;
        this.attached = attached;
        this.turn = turn & 3;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Take the tool out; the block drops nothing afterwards. */
    public ItemStack take() {
        ItemStack t = tool;
        tool = ItemStack.EMPTY;
        setChanged();
        return t;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Tool", tool.save(new CompoundTag()));
        tag.putByte("Attached", (byte) attached.get3DDataValue());
        tag.putByte("Turn", (byte) turn);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tool = ItemStack.of(tag.getCompound("Tool"));
        attached = Direction.from3DDataValue(tag.getByte("Attached"));
        turn = tag.getByte("Turn") & 3;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag t = pkt.getTag();
        if (t != null) load(t);
    }
}
