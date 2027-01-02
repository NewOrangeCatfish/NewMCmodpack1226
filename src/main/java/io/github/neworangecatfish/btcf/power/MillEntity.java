package io.github.neworangecatfish.btcf.power;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.resources.ResourceLocation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

/**
 * Base of the three power sources that are entities (wind mill, vertical wind mill, water wheel).
 * Server side: every 20 ticks ({@link #fullUpdate}) it checks the free area and the axle, computes its speed,
 * and turns the centre axle(s) into source axles while it gives power. Client side it only spins.
 */
public abstract class MillEntity extends Entity {
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(MillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AXIS = SynchedEntityData.defineId(MillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BLADES = SynchedEntityData.defineId(MillEntity.class, EntityDataSerializers.INT);
    private int nextBlade;

    /** Hit points used: 160 is the end. */
    protected float damage;
    /** Ticks a storm has been blowing on this mill. */
    protected int stormTicks;
    /** Whether the centre axle(s) are currently switched to source axles by this mill. */
    protected boolean givingPower;
    /** GameTest seam: when set, replaces the real sky and storm checks (the test arena sits deep underground). Not saved. */
    private Boolean testSky;
    private Boolean testStorm;
    private boolean manualUpdate;
    /** Client spin angle in degrees. */
    public float angle;
    public float oldAngle;

    protected MillEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = true; // BTW: nothing can be built inside a mill
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SPEED, 0f);
        entityData.define(AXIS, Direction.Axis.Y.ordinal());
        entityData.define(BLADES, 0);
    }

    /** Sails that take dye, 0 for a mill without cloth. */
    public int bladeCount() {
        return 0;
    }

    /** Wool colour id 0 to 15 (0 = white, undyed) of one blade. */
    public int getBladeColor(int blade) {
        return (entityData.get(BLADES) >> (4 * blade)) & 15;
    }

    public void setBladeColor(int blade, int color) {
        int v = entityData.get(BLADES);
        v = (v & ~(15 << (4 * blade))) | ((color & 15) << (4 * blade));
        entityData.set(BLADES, v);
    }

    /** Dye or dung (brown) colours the blades one per right click, in turn (BTW rule). */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (bladeCount() == 0) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        int color = -1;
        if (held.getItem() instanceof DyeItem dye) color = dye.getDyeColor().getId();
        else if (!held.isEmpty() && ForgeRegistries.ITEMS.getKey(held.getItem()).equals(new ResourceLocation(BtcfInfo.MOD_ID, "dung"))) color = DyeColor.BROWN.getId();
        if (color < 0) return InteractionResult.PASS;
        if (!level().isClientSide) {
            setBladeColor(nextBlade, color);
            nextBlade = (nextBlade + 1) % bladeCount();
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** The axle cells this mill turns into source axles. */
    protected List<BlockPos> axleCells(BlockPos c) {
        return List.of(c);
    }

    /** BTW: a mill that is not turning its axle, but finds it powered from elsewhere, comes off. */
    private boolean axlePoweredByOthers(ServerLevel level, BlockPos c) {
        if (givingPower) return false;
        for (BlockPos p : axleCells(c)) {
            if (MechPower.axleLevel(level.getBlockState(p)) > 0) return true;
        }
        return false;
    }

    /** BTW: a mill that anything moves (a piston) comes off. */
    @Override
    public void move(MoverType type, Vec3 delta) {
        if (type == MoverType.PISTON || type == MoverType.SHULKER || type == MoverType.SHULKER_BOX) breakMill(true);
    }

    public float getSpeed() {
        return entityData.get(SPEED);
    }

    protected void setSpeed(float s) {
        entityData.set(SPEED, s);
    }

    public Direction.Axis getMillAxis() {
        return Direction.Axis.values()[entityData.get(AXIS)];
    }

    public void setMillAxis(Direction.Axis a) {
        entityData.set(AXIS, a.ordinal());
        setBoundingBox(makeBoundingBox());
    }

    /** The block of the centre axle. */
    public BlockPos centre() {
        return BlockPos.containing(getX(), getY(), getZ());
    }

    /** Item this mill drops when it breaks. */
    protected abstract Item dropItem();

    /** Width (along the disk), height (along the disk) and depth (along the axle) of the bounding box in blocks. */
    protected abstract float[] boxSize();

    /** True when this mill needs a vertical axle line. */
    public boolean isVertical() {
        return false;
    }

    /** Is the structure around the centre still valid (free area, axles)? */
    protected abstract boolean structureValid(ServerLevel level, BlockPos c);

    /** Speed in degrees per tick, signed. Called on the server. */
    protected abstract float computeSpeed(ServerLevel level, BlockPos c);

    /** Does a thunderstorm with rain blow on this mill, so that it overpowers? */
    protected boolean stormOverpowers(ServerLevel level, BlockPos c) {
        return false;
    }

    /** Switches the axle(s) between plain and source. */
    protected abstract void applyPower(ServerLevel level, BlockPos c, boolean give);

    /** Runs the overpower walk along the line(s) of this mill. */
    protected abstract void overpower(ServerLevel level, BlockPos c);

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AXIS.equals(key)) {
            setBoundingBox(makeBoundingBox());   // the client gets the axis after the spawn: its hit box must follow
        }
    }

    @Override
    protected AABB makeBoundingBox() {
        float[] s = boxSize();
        float w = s[0], h = s[1], d = s[2];
        Direction.Axis a = getMillAxis();
        double hx, hy, hz;
        if (isVertical()) {
            hx = w / 2; hy = h / 2; hz = d / 2; // for the vertical mill d is the second horizontal extent
        } else if (a == Direction.Axis.X) {
            hx = d / 2; hy = h / 2; hz = w / 2;
        } else {
            hx = w / 2; hy = h / 2; hz = d / 2;
        }
        return new AABB(getX() - hx, getY() - hy, getZ() - hz, getX() + hx, getY() + hy, getZ() + hz);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            oldAngle = angle;
            angle += getSpeed();
            return;
        }
        if (damage > 0) damage--;
        if (!manualUpdate && (tickCount + getId()) % PowerRules.MILL_UPDATE_TICKS == 0) fullUpdate();
    }

    /** One full check (every 20 ticks). Public so GameTests can step it. */
    public void fullUpdate() {
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        BlockPos c = centre();
        if (!structureValid(sl, c) || axlePoweredByOthers(sl, c)) {
            breakMill(true);
            return;
        }
        float speed = computeSpeed(sl, c);
        setSpeed(speed);
        boolean give = Math.abs(speed) > PowerRules.MILL_MIN_SPEED;
        if (give != givingPower) {
            givingPower = give;
            applyPower(sl, c, give);
        }
        if (give && stormOverpowers(sl, c)) {
            if (PowerRules.overpowerActive(stormTicks)) overpower(sl, c);
            else stormTicks += PowerRules.MILL_UPDATE_TICKS;
        } else {
            stormTicks = 0;
        }
    }

    /** For GameTests only: fix the answers of the sky and storm checks of this mill. */
    public void forceWeatherForTests(boolean openSky, boolean storm) {
        testSky = openSky;
        testStorm = storm;
    }

    /** For GameTests only: no automatic 20 tick update, the test calls {@link #fullUpdate} itself. */
    public void setManualUpdateForTests(boolean manual) {
        manualUpdate = manual;
    }

    protected final boolean skyOpen(Level level, BlockPos pos) {
        return testSky != null ? testSky : PowerWalk.openSky(level, pos);
    }

    protected final boolean stormOn(Level level, BlockPos pos) {
        return testStorm != null ? testStorm : PowerWalk.stormRainOn(level, pos);
    }

    public boolean isGivingPower() {
        return givingPower;
    }

    public void breakMill(boolean drop) {
        if (level().isClientSide || isRemoved()) return;
        if (drop) spawnAtLocation(dropItem());
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy() && givingPower && level() instanceof ServerLevel sl) {
            givingPower = false;
            applyPower(sl, centre(), false);
        }
        super.remove(reason);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (src.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            breakMill(false);
            return true;
        }
        damage += PowerRules.MILL_HIT_MULTIPLIER * amount;
        if (damage >= PowerRules.MILL_MAX_DAMAGE) breakMill(true);
        return true;
    }

    @Override
    public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) {
        // Lightning removes the mill without a drop (only when fire ticks are on in BTW; we keep it simple).
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK)) breakMill(false);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public void push(Entity e) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        damage = tag.getFloat("Damage");
        stormTicks = tag.getInt("StormTicks");
        entityData.set(BLADES, tag.getInt("Blades"));
        nextBlade = tag.getInt("NextBlade");
        givingPower = tag.getBoolean("Giving");
        setSpeed(tag.getFloat("Speed"));
        int a = tag.getInt("Axis");
        entityData.set(AXIS, Math.max(0, Math.min(2, a)));
        setBoundingBox(makeBoundingBox());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
        tag.putInt("StormTicks", stormTicks);
        tag.putInt("Blades", entityData.get(BLADES));
        tag.putInt("NextBlade", nextBlade);
        tag.putBoolean("Giving", givingPower);
        tag.putFloat("Speed", getSpeed());
        tag.putInt("Axis", entityData.get(AXIS));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    /** All blocks of a 1-thick square disk (side 2*r+1) around the centre except the centre column check is up to callers. */
    protected static boolean diskFree(ServerLevel level, BlockPos c, Direction.Axis axis, int r, boolean allowWater) {
        for (int u = -r; u <= r; u++) {
            for (int v = -r; v <= r; v++) {
                if (u == 0 && v == 0) continue;
                BlockPos p = axis == Direction.Axis.X ? c.offset(0, v, u) : c.offset(u, v, 0);
                BlockState s = level.getBlockState(p);
                if (s.isAir()) continue;
                // BTW: real water only, not a water plant or a waterlogged block
                if (allowWater && s.is(net.minecraft.world.level.block.Blocks.WATER)) continue;
                return false;
            }
        }
        return true;
    }
}
