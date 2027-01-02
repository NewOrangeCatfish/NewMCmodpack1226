package io.github.neworangecatfish.btcf.power;

import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * One entity that carries the anchor, the platform blocks linked to it (6-neighbour path from the platform right under the
 * anchor, inside a 5 x 5 x 5 box around that platform) and a rail or redstone wire on top of a platform. It moves one block
 * per 20 ticks (0.05 blocks per tick), stops at solid blocks (cobweb does not stop it), breaks soft blocks, pushes entities
 * up and destroys mills in the way. BTW uses three entity classes for this; the behaviour is the same, one class is simpler.
 */
public class MovingPlatformEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> MEMBERS = SynchedEntityData.defineId(MovingPlatformEntity.class, EntityDataSerializers.COMPOUND_TAG);
    public static final int STEP_TICKS = 20;
    public static final int BOX_HALF = 2;
    public static final float CRUSH_DAMAGE = 1.0f;

    /** A carried block, relative to the anchor cell. */
    public record Member(BlockPos rel, BlockState state) {}

    private List<Member> members = new ArrayList<>();
    private BlockPos origin = BlockPos.ZERO; // the cell of the anchor block at the start of the current step
    private BlockPos pulley = BlockPos.ZERO;
    private int dir = 1;
    private int step = 0;
    private boolean first = true;

    public MovingPlatformEntity(EntityType<? extends MovingPlatformEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MEMBERS, new CompoundTag());
    }

    public List<Member> getMembers() {
        return members;
    }

    public int getMoveDirection() {
        return dir;
    }

    public int getStep() {
        return step;
    }

    // ---- start -----------------------------------------------------------------------------------------------------

    /** Called by the pulley. Starts a moving platform if the pulley wants to move something that is hanging under it. */
    public static void tryStart(ServerLevel level, BlockPos pulley) {
        int dir = PulleyBlock.desiredDirection(level, pulley);
        PulleyBlockEntity be = BlockEntityHost.unwrap(level.getBlockEntity(pulley), PulleyBlockEntity.class);
        if (dir == 0 || be == null) return;
        if (be.getMovingEntityId() != -1) {
            Entity e = level.getEntity(be.getMovingEntityId());
            if (e instanceof MovingPlatformEntity && !e.isRemoved()) return;
            be.setMovingEntityId(-1);
        }
        BlockPos p = pulley.below();
        while (level.getBlockState(p).getBlock() instanceof RopeBlock) p = p.below();
        BlockState anchor = level.getBlockState(p);
        // BTW: only an anchor that stands upright hangs from a pulley; turned ones are for rope ladders
        if (!(anchor.getBlock() instanceof AnchorBlock) || anchor.getValue(AnchorBlock.FACING) != Direction.UP) return;
        if (dir < 0 && be.getRope() < ropeNeeded(pulley, p)) return;
        List<Member> members = collect(level, p);
        // BTW only starts down with air or a platform under the anchor
        BlockState under = level.getBlockState(p.below());
        if (dir < 0 && !under.isAir() && !(under.getBlock() instanceof PlatformBlock)) return;
        if (!canStep(level, p, members, dir)) return;
        MovingPlatformEntity e = PowerRegistry.MOVING_PLATFORM_ENTITY.get().create(level);
        if (e == null) return;
        e.members = members;
        e.origin = p;
        e.pulley = pulley;
        e.dir = dir;
        for (Member m : members) level.setBlock(p.offset(m.rel), Blocks.AIR.defaultBlockState(), 2 | 16);
        e.syncMembers();
        e.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        level.addFreshEntity(e);
        be.setMovingEntityId(e.getId());
    }

    /** Lowering needs 2 rope when the anchor hangs right under the pulley, otherwise 1 (power.json platform rules). */
    static int ropeNeeded(BlockPos pulley, BlockPos anchorCell) {
        return anchorCell.equals(pulley.below()) ? 2 : 1;
    }

    /** The anchor block and everything that travels with it. */
    static List<Member> collect(ServerLevel level, BlockPos anchor) {
        List<Member> out = new ArrayList<>();
        out.add(new Member(BlockPos.ZERO, level.getBlockState(anchor)));
        BlockPos p0 = anchor.below();
        if (!(level.getBlockState(p0).getBlock() instanceof PlatformBlock)) return out;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(p0);
        seen.add(p0);
        while (!queue.isEmpty()) {
            BlockPos c = queue.poll();
            out.add(new Member(c.subtract(anchor), level.getBlockState(c)));
            for (Direction d : Direction.values()) {
                BlockPos n = c.relative(d);
                if (seen.contains(n) || Math.abs(n.getX() - p0.getX()) > BOX_HALF || Math.abs(n.getY() - p0.getY()) > BOX_HALF
                        || Math.abs(n.getZ() - p0.getZ()) > BOX_HALF) continue;
                // BTW: with several anchors on one platform, each takes the blocks that are closer to it than to the others
                if (level.getBlockState(n).getBlock() instanceof PlatformBlock && n.distManhattan(p0) <= distToAnchorPoint(level, n)) {
                    seen.add(n);
                    queue.add(n);
                }
            }
        }
        // a rail or redstone wire on top of a platform rides along
        List<Member> extra = new ArrayList<>();
        for (BlockPos c : seen) {
            BlockPos top = c.above();
            BlockState ts = level.getBlockState(top);
            // BTW carries only flat rails
            boolean flatRail = ts.getBlock() instanceof BaseRailBlock rail && !rail.getRailDirection(ts, level, top, null).isAscending();
            if (flatRail || ts.getBlock() instanceof RedStoneWireBlock) {
                extra.add(new Member(top.subtract(anchor), ts));
            }
        }
        out.addAll(extra);
        return out;
    }

    /** Steps to the nearest platform within 2 blocks that has an upright anchor on it and is joined to {@code from}. */
    private static int distToAnchorPoint(ServerLevel level, BlockPos from) {
        int best = Integer.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-BOX_HALF, -BOX_HALF, -BOX_HALF), from.offset(BOX_HALF, BOX_HALF, BOX_HALF))) {
            if (p.distManhattan(from) >= best || !(level.getBlockState(p).getBlock() instanceof PlatformBlock)) continue;
            BlockState above = level.getBlockState(p.above());
            if (above.getBlock() instanceof AnchorBlock && above.getValue(AnchorBlock.FACING) == Direction.UP
                    && joined(level, p.immutable(), from)) {
                best = p.distManhattan(from);
            }
        }
        return best;
    }

    /** Is {@code target} reached from {@code start} through platforms inside the 5 x 5 x 5 box around {@code start}? */
    private static boolean joined(ServerLevel level, BlockPos start, BlockPos target) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos c = queue.poll();
            if (c.equals(target)) return true;
            for (Direction d : Direction.values()) {
                BlockPos n = c.relative(d);
                if (Math.abs(n.getX() - start.getX()) <= BOX_HALF && Math.abs(n.getY() - start.getY()) <= BOX_HALF
                        && Math.abs(n.getZ() - start.getZ()) <= BOX_HALF && level.getBlockState(n).getBlock() instanceof PlatformBlock
                        && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return false;
    }

    /** Can every member move one block in {@code dir}? Cells they move into must be free or soft (cobweb, rope, replaceable). */
    static boolean canStep(ServerLevel level, BlockPos anchor, List<Member> members, int dir) {
        Set<BlockPos> mine = new HashSet<>();
        for (Member m : members) mine.add(anchor.offset(m.rel));
        for (Member m : members) {
            BlockPos dest = anchor.offset(m.rel).above(dir);
            if (!mine.contains(dest) && !canPassInto(level, dest)) return false;
        }
        return true;
    }

    private static boolean canPassInto(ServerLevel level, BlockPos dest) {
        if (dest.getY() < level.getMinBuildHeight() || dest.getY() >= level.getMaxBuildHeight()) return false;
        BlockState s = level.getBlockState(dest);
        if (s.isAir() || s.getBlock() instanceof RopeBlock || s.is(Blocks.COBWEB)) return true;
        return s.getCollisionShape(level, dest).isEmpty();
    }

    // ---- ticking ---------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            carryRiders();
            return;
        }
        if (step == 0 && !beginStep(sl)) return;
        step++;
        setPos(origin.getX() + 0.5, origin.getY() + dir * (step / (double) STEP_TICKS), origin.getZ() + 0.5);
        pushAndCrush(sl);
        carryRiders();
        if (step >= STEP_TICKS) completeStep(sl);
    }

    /**
     * BTW pushEntity and clientPushPlayer: whatever stands on a carried platform is kept on top of it. The collision box of this one
     * entity spans every carried platform, and vanilla does not stop something that is already inside a box, so without this a rider
     * next to the anchor or between walls of platforms fell through. The player moves on their own client, everything else on the
     * server.
     */
    private void carryRiders() {
        for (Entity e : level().getEntities(this, carriedBox().inflate(0.0, 1.0, 0.0), x -> !(x instanceof MovingPlatformEntity)
                && !(x instanceof MillEntity) && !x.isSpectator() && !x.isPassenger())) {
            double top = platformTopUnder(e);
            if (Double.isNaN(top) || e.getDeltaMovement().y > 0.1) continue;
            boolean player = e instanceof net.minecraft.world.entity.player.Player;
            if (level().isClientSide ? !(player && ((net.minecraft.world.entity.player.Player) e).isLocalPlayer()) : player) {
                if (!level().isClientSide && e instanceof net.minecraft.server.level.ServerPlayer sp) {
                    ((io.github.neworangecatfish.btcf.mixin.GamePacketListenerAccessor) sp.connection).btcf$setAboveGroundTickCount(0);
                }
                continue;
            }
            e.setPos(e.getX(), top, e.getZ());
            if (e.getDeltaMovement().y < 0) e.setDeltaMovement(e.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            e.setOnGround(true);
            e.fallDistance = 0.0F;
        }
    }

    /** The top of the carried platform this entity stands on (its feet within half a block below or just above it), or NaN. */
    private double platformTopUnder(Entity e) {
        AABB box = e.getBoundingBox();
        double best = Double.NaN;
        for (Member m : members) {
            if (!(m.state.getBlock() instanceof PlatformBlock)) continue;
            double x = getX() - 0.5 + m.rel.getX(), top = getY() + m.rel.getY() + 1, z = getZ() - 0.5 + m.rel.getZ();
            if (box.maxX <= x || box.minX >= x + 1 || box.maxZ <= z || box.minZ >= z + 1) continue;
            if (e.getY() > top - 0.5 && e.getY() <= top + 0.1 && (Double.isNaN(best) || top > best)) best = top;
        }
        return best;
    }

    private boolean beginStep(ServerLevel sl) {
        if (!first && PulleyBlock.desiredDirection(sl, pulley) != dir) {
            finish(sl);
            return false;
        }
        first = false;
        if (!canStep(sl, origin, members, dir)) {
            finish(sl);
            return false;
        }
        PulleyBlockEntity be = BlockEntityHost.unwrap(sl.getBlockEntity(pulley), PulleyBlockEntity.class);
        if (be == null) {
            finish(sl);
            return false;
        }
        if (dir < 0) {
            if (be.getRope() < ropeNeeded(pulley, origin) || !be.takeRope(1)) {
                finish(sl);
                return false;
            }
        } else {
            BlockPos dest = origin.above();
            if (sl.getBlockState(dest).getBlock() instanceof RopeBlock) {
                sl.setBlock(dest, Blocks.AIR.defaultBlockState(), 3);
                be.addRope(1);
            }
        }
        // soft blocks in the way are broken and dropped
        Set<BlockPos> mine = new HashSet<>();
        for (Member m : members) mine.add(origin.offset(m.rel));
        for (Member m : members) {
            BlockPos dest = origin.offset(m.rel).above(dir);
            if (mine.contains(dest)) continue;
            BlockState s = sl.getBlockState(dest);
            if (!s.isAir() && !(s.getBlock() instanceof RopeBlock)) sl.destroyBlock(dest, true);
        }
        return true;
    }

    private void completeStep(ServerLevel sl) {
        BlockPos old = origin;
        origin = origin.above(dir);
        step = 0;
        if (dir < 0 && sl.getBlockState(old).isAir()) {
            // the rope follows the anchor down; the pulley already paid for it
            sl.setBlock(old, PowerRegistry.ROPE.get().defaultBlockState(), 3);
        }
    }

    private void pushAndCrush(ServerLevel sl) {
        AABB bb = carriedBox();
        for (MillEntity mill : sl.getEntitiesOfClass(MillEntity.class, bb)) mill.breakMill(true);
        if (dir > 0) {
            for (Entity e : sl.getEntities(this, bb.inflate(0.0, 0.05, 0.0), x -> !(x instanceof MovingPlatformEntity) && !(x instanceof MillEntity))) {
                e.move(MoverType.SHULKER_BOX, new Vec3(0, 0.05, 0));
                // pushed into a block: crushed (damage 1.0 per hit, the usual hurt immunity spaces the hits)
                if (e instanceof net.minecraft.world.entity.LivingEntity le && sl.getBlockCollisions(le, le.getBoundingBox()).iterator().hasNext()) {
                    le.hurt(sl.damageSources().generic(), CRUSH_DAMAGE);
                }
            }
        } else {
            // coming down on something that stands under the platform
            for (Entity e : sl.getEntities(this, bb.inflate(0.0, 0.05, 0.0), x -> x instanceof net.minecraft.world.entity.LivingEntity)) {
                if (e.getBoundingBox().minY < bb.minY && e.getBoundingBox().maxY > bb.minY + 0.05 && e.getBoundingBox().intersects(bb)) {
                    ((net.minecraft.world.entity.LivingEntity) e).hurt(sl.damageSources().generic(), CRUSH_DAMAGE);
                }
            }
        }
    }

    /** Puts every member back as a block at its aligned cell and removes the entity. */
    private void finish(ServerLevel sl) {
        for (Member m : members) {
            BlockPos at = origin.offset(m.rel);
            BlockState cur = sl.getBlockState(at);
            if (!cur.isAir() && !cur.canBeReplaced()) {
                net.minecraft.world.level.block.Block.popResource(sl, at, new net.minecraft.world.item.ItemStack(m.state.getBlock()));
            } else {
                sl.setBlock(at, m.state, 3);
            }
        }
        PulleyBlockEntity hosted = BlockEntityHost.unwrap(sl.getBlockEntity(pulley), PulleyBlockEntity.class);
        if (hosted != null) hosted.setMovingEntityId(-1);
        BlockState ps = sl.getBlockState(pulley);
        if (ps.getBlock() instanceof PulleyBlock) sl.scheduleTick(pulley, ps.getBlock(), 2);
        // BTW puts players on top of the new blocks: a rider a hair inside one would be pushed out sideways and off the edge
        for (Entity e : sl.getEntities(this, carriedBox().inflate(0.0, 1.0, 0.0), x -> !x.isSpectator() && !x.isPassenger())) {
            double top = platformTopUnder(e);
            if (!Double.isNaN(top) && e.getY() < top) e.teleportTo(e.getX(), top, e.getZ());
        }
        members = new ArrayList<>();
        discard();
    }

    // ---- members, box, save ----------------------------------------------------------------------------------------

    private void syncMembers() {
        entityData.set(MEMBERS, writeMembers());
        setBoundingBox(makeBoundingBox());
    }

    private CompoundTag writeMembers() {
        ListTag list = new ListTag();
        for (Member m : members) {
            CompoundTag t = new CompoundTag();
            t.putInt("x", m.rel.getX());
            t.putInt("y", m.rel.getY());
            t.putInt("z", m.rel.getZ());
            t.put("s", NbtUtils.writeBlockState(m.state));
            list.add(t);
        }
        CompoundTag root = new CompoundTag();
        root.put("m", list);
        return root;
    }

    private void readMembers(CompoundTag root) {
        List<Member> out = new ArrayList<>();
        for (Tag t : root.getList("m", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new Member(new BlockPos(c.getInt("x"), c.getInt("y"), c.getInt("z")),
                    NbtUtils.readBlockState(level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), c.getCompound("s"))));
        }
        members = out;
        setBoundingBox(makeBoundingBox());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MEMBERS.equals(key) && level().isClientSide) readMembers(entityData.get(MEMBERS));
    }

    /** What collides: the carried platforms (the anchor plate and a rail on top are not solid while they move). */
    @Override
    protected AABB makeBoundingBox() {
        if (members == null || members.isEmpty()) return super.makeBoundingBox();
        boolean platforms = members.stream().anyMatch(m -> m.state.getBlock() instanceof PlatformBlock);
        return boxOf(platforms);
    }

    /** Every carried block: for what the platform runs into, and for drawing. */
    private AABB carriedBox() {
        return members.isEmpty() ? getBoundingBox() : boxOf(false);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return carriedBox();
    }

    private AABB boxOf(boolean platformsOnly) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Member m : members) {
            if (platformsOnly && !(m.state.getBlock() instanceof PlatformBlock)) continue;
            minX = Math.min(minX, m.rel.getX());
            maxX = Math.max(maxX, m.rel.getX());
            minY = Math.min(minY, m.rel.getY());
            maxY = Math.max(maxY, m.rel.getY());
            minZ = Math.min(minZ, m.rel.getZ());
            maxZ = Math.max(maxZ, m.rel.getZ());
        }
        double bx = getX() - 0.5, bz = getZ() - 0.5;
        return new AABB(bx + minX + 0.01, getY() + minY, bz + minZ + 0.01, bx + maxX + 0.99, getY() + maxY + 1, bz + maxZ + 0.99);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        dir = tag.getInt("Dir") == 0 ? 1 : tag.getInt("Dir");
        step = tag.getInt("Step");
        first = tag.getBoolean("First");
        origin = new BlockPos(tag.getInt("Ox"), tag.getInt("Oy"), tag.getInt("Oz"));
        pulley = new BlockPos(tag.getInt("Px"), tag.getInt("Py"), tag.getInt("Pz"));
        readMembers(tag.getCompound("Members"));
        entityData.set(MEMBERS, tag.getCompound("Members"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Dir", dir);
        tag.putInt("Step", step);
        tag.putBoolean("First", first);
        tag.putInt("Ox", origin.getX());
        tag.putInt("Oy", origin.getY());
        tag.putInt("Oz", origin.getZ());
        tag.putInt("Px", pulley.getX());
        tag.putInt("Py", pulley.getY());
        tag.putInt("Pz", pulley.getZ());
        tag.put("Members", writeMembers());
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
