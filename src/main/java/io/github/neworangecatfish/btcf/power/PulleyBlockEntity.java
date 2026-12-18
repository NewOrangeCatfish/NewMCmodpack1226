package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the rope a pulley stores (BTW: 4 slots of rope; here one counter, up to 4 stacks of 64) and the id of its moving platform. */
public class PulleyBlockEntity extends BlockEntity {
    public static final int MAX_ROPE = 4 * 64;

    private int rope;
    private int movingEntityId = -1;

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(PowerRegistry.PULLEY_ENTITY_TYPE.get(), pos, state);
    }

    public int getRope() {
        return rope;
    }

    /** Adds up to {@code n} rope, returns how many were taken. */
    public int addRope(int n) {
        int take = Math.max(0, Math.min(n, MAX_ROPE - rope));
        rope += take;
        if (take > 0) setChanged();
        return take;
    }

    /** Takes {@code n} rope if the pulley has that many. */
    public boolean takeRope(int n) {
        if (rope < n) return false;
        rope -= n;
        setChanged();
        return true;
    }

    public int takeAllRope() {
        int r = rope;
        rope = 0;
        setChanged();
        return r;
    }

    /** Entity id of the platform this pulley moves right now, or -1. Not saved: a reload finds the entity by its pulley position. */
    public int getMovingEntityId() {
        return movingEntityId;
    }

    public void setMovingEntityId(int id) {
        movingEntityId = id;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Rope", rope);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        rope = tag.getInt("Rope");
    }
}
