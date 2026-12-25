package io.github.neworangecatfish.btcf.brick;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Drying counter of a crude brick (BTW UnfiredBrickTileEntity, read). One tick of full sky light (15 after the night,
 * rain and thunder reduction) with no snow cover on top adds 1; at 11900 the brick is baked. Otherwise rain on the
 * brick removes 10 per tick. The displayed stage is {@code counter / 11900 * 7 + 1} (clamped to 7), 0 at counter 0.
 */
public class CrudeBrickBlockEntity extends BlockEntity {
    public static final int TIME_TO_COOK = 5950; // BTW 11900, halved on purpose (grind cut, owner 2026-12-20)
    public static final int RAIN_DECAY = 10;

    private int counter;
    private boolean cooking;

    public CrudeBrickBlockEntity(BlockPos pos, BlockState state) {
        super(BrickRegistry.CRUDE_BRICK_BE.get(), pos, state);
    }

    public int counter() {
        return counter;
    }

    public void setCounter(int c) {
        counter = c;
        setChanged();
    }

    public boolean isCooking() {
        return cooking;
    }

    /** Pure stage rule, tested without a world. */
    public static int stage(int counter) {
        if (counter <= 0) return 0;
        return Math.max(0, Math.min(7, (int) (counter / (float) TIME_TO_COOK * 7.0F) + 1));
    }

    /** Pure counter step: {@code sunny} adds 1, rain (when not sunny) removes 10, never below 0. */
    public static int step(int counter, boolean sunny, boolean rainingOnBrick) {
        if (sunny) return counter + 1;
        if (rainingOnBrick) return Math.max(0, counter - RAIN_DECAY);
        return counter;
    }

    public static boolean isSunny(Level level, BlockPos pos) {
        if (driesInTheDark(level) && !level.getBlockState(pos.above()).is(Blocks.SNOW)) return true;
        boolean full = level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken() >= 15;
        return full && !level.getBlockState(pos.above()).is(Blocks.SNOW);
    }

    /**
     * Nightmare Mode (NM UnfiredBrickTileEntityMixin, MIT): bricks still dry during an eclipse, and through the daytime under
     * Dark Stormy Night, whatever the sky looks like.
     */
    public static boolean driesInTheDark(Level level) {
        if (level.isClientSide || level.dimension() != Level.OVERWORLD
                || !io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            return false;
        }
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.eclipse()) return true;
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.darkStormyNight() && time > 0 && time < 13000;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrudeBrickBlockEntity be) {
        tick(level, pos, state, be, isSunny(level, pos));
    }

    /** One tick with the sunlight decision made by the caller (the tests choose it). */
    public static void tick(Level level, BlockPos pos, BlockState state, CrudeBrickBlockEntity be, boolean sunny) {
        be.cooking = sunny;
        be.counter = step(be.counter, be.cooking, !be.cooking && level.isRainingAt(pos.above()));
        if (be.counter >= TIME_TO_COOK) {
            level.setBlock(pos, BrickRegistry.PLACED_BRICK.get().defaultBlockState()
                    .setValue(BrickShape.AXIS, state.getValue(BrickShape.AXIS)), 3);
            return;
        }
        int stage = stage(be.counter);
        if (state.getValue(CrudeBrickBlock.COOK) != stage) {
            level.setBlock(pos, state.setValue(CrudeBrickBlock.COOK, stage), 3);
        }
        if ((level.getGameTime() & 31) == 0) be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("CookCounter", counter);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        counter = tag.getInt("CookCounter");
    }
}
