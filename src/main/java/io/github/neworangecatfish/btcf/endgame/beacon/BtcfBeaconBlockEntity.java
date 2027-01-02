package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW beacon. Every 80 ticks (plus a random per-block offset) it looks at the block under it, builds the pyramid
 * level (1 to 4: a square of side 2n+1, n blocks down, all the same block), and checks the sky. The base block
 * picks the effect (tag {@code btcf:beacon_base/<effect>}). The result goes into {@link BeaconLocations} so players,
 * mobs and the respawn rules can ask for the effect at a position.
 */
public class BtcfBeaconBlockEntity extends BlockEntity {
    private int levels;
    private BeaconKind kind;
    private final int updateOffset;
    /** Set by the respawn code when a player respawned here; the spawn-anchor effect plays its sound on the next tick. */
    public boolean playerRespawned;

    public BtcfBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(EndgameRegistry.BEACON_BE.get(), pos, state);
        this.updateOffset = Math.floorMod(pos.hashCode() * 31, BeaconRules.UPDATE_INTERVAL);
    }

    public int getLevels() {
        return levels;
    }

    public BeaconKind getKind() {
        return kind;
    }

    public boolean isActive() {
        return kind != null && levels > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BtcfBeaconBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if ((sl.getGameTime() + be.updateOffset) % BeaconRules.UPDATE_INTERVAL == 0) be.updatePowerState(sl);
        // BTW SpawnAnchorBeaconEffect: a working soulforged steel beacon moans now and then from its pyramid
        if (be.kind == BeaconKind.SPAWN_ANCHOR && be.levels > 0 && sl.random.nextInt(60) <= be.levels) {
            int x = sl.random.nextInt(be.levels * 2 + 1) - be.levels;
            int z = sl.random.nextInt(be.levels * 2 + 1) - be.levels;
            sl.playSound(null, pos.offset(x, -be.levels, z), SoundEvents.GHAST_AMBIENT, SoundSource.BLOCKS, 0.5F, sl.random.nextFloat() * 0.4F + 0.25F);
        }
        if (be.playerRespawned && be.kind == BeaconKind.SPAWN_ANCHOR) {
            be.playerRespawned = false;
            sl.levelEvent(2225, pos, 1);
            sl.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 1.0F + sl.random.nextFloat() * 0.1F, 1.0F + sl.random.nextFloat() * 0.1F);
        }
    }

    /** Recompute the pyramid and the effect. Public so GameTests can force an update without waiting 80 ticks. */
    public void updatePowerState(ServerLevel level) {
        BlockPos pos = getBlockPos();
        if (!level.hasChunksAt(pos.getX() - 4, pos.getY(), pos.getZ() - 4, pos.getX() + 4, pos.getY(), pos.getZ() + 4)) return;
        BlockState below = level.getBlockState(pos.below());
        BeaconKind newKind = kindFor(below);
        if (newKind == null || !canSeeSky(level, pos)) {
            setPowerState(level, null, 0);
            return;
        }
        int newLevel = BeaconRules.pyramidLevel(n -> isPyramidLevelValid(level, pos, n, below));
        if (newLevel <= 0) {
            setPowerState(level, null, 0);
        } else {
            setPowerState(level, newKind, newLevel);
            BtcfAdvancementApi.fireNear(level, pos, 16.0, "beacon",
                    BtcfAdvancementApi.facts("effect", newKind.key().toString(), "level", Integer.toString(newLevel)));
        }
    }

    public static BeaconKind kindFor(BlockState below) {
        for (BeaconKind k : BeaconKind.values()) if (below.is(k.baseTag)) return k;
        return null;
    }

    private static boolean isPyramidLevelValid(Level level, BlockPos pos, int n, BlockState base) {
        int y = pos.getY() - n;
        if (y < level.getMinBuildHeight()) return false;
        for (int x = pos.getX() - n; x <= pos.getX() + n; x++) {
            for (int z = pos.getZ() - n; z <= pos.getZ() + n; z++) {
                if (level.getBlockState(new BlockPos(x, y, z)).getBlock() != base.getBlock()) return false;
            }
        }
        return true;
    }

    private static final java.util.Map<String, Boolean> FORCED_SKY = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Pins the sky answer for one beacon position (null removes the pin). The GameTest arena is generated deep
     * underground, so the real sky check can never pass there (same reason as in the power tests).
     */
    public static void forceSky(Level level, BlockPos pos, Boolean seesSky) {
        String key = level.dimension().location() + "@" + pos.asLong();
        if (seesSky == null) FORCED_SKY.remove(key); else FORCED_SKY.put(key, seesSky);
    }

    /** Nether: everything above is air or bedrock up to the roof. Elsewhere: the column above must see the sky. */
    public static boolean canSeeSky(Level level, BlockPos pos) {
        Boolean forced = FORCED_SKY.get(level.dimension().location() + "@" + pos.asLong());
        if (forced != null) return forced;
        if (level.dimension() == Level.NETHER) {
            for (int y = pos.getY() + 1; y < level.getMaxBuildHeight(); y++) {
                BlockState s = level.getBlockState(new BlockPos(pos.getX(), y, pos.getZ()));
                if (!s.isAir() && !s.is(Blocks.BEDROCK)) return false;
            }
            return true;
        }
        return level.canSeeSky(pos.above());
    }

    /** Sets the power state and runs the on/off sounds, hellfire ignition and the effect lists. Also the hook for tests. */
    public void setPowerState(ServerLevel level, BeaconKind newKind, int newLevel) {
        int oldLevel = levels;
        BeaconKind oldKind = kind;
        boolean changed = oldLevel != newLevel || oldKind != newKind;
        kind = newKind;
        levels = newLevel;
        if (!changed) return;
        BlockPos pos = getBlockPos();
        BeaconLocations.get(level).set(pos, newKind, newLevel);
        if (newKind != null && oldLevel <= 0 && newLevel > 0) {
            level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 1.0F + level.random.nextFloat() * 0.1F, 1.0F + level.random.nextFloat() * 0.1F);
            if (newKind == BeaconKind.SPAWN_ANCHOR) {
                level.playSound(null, pos, SoundEvents.GHAST_SCREAM, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.4F + 0.25F);
            } else if (newKind == BeaconKind.COMPANION) {
                level.playSound(null, pos, SoundEvents.WOLF_HOWL, SoundSource.BLOCKS, 1.2F + level.random.nextFloat() * 0.2F, 1.0F - level.random.nextFloat() * 0.2F);
            }
        }
        if (newKind == null && oldKind != null && oldLevel > 0) {
            level.playSound(null, pos, SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 1.0F + level.random.nextFloat() * 0.1F, 1.0F + level.random.nextFloat() * 0.1F);
        }
        if (newKind == BeaconKind.HELLFIRE) igniteHellfirePyramid(level);
        setChanged();
        level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 3);
    }

    /** Called when the block is removed: takes the beacon out of the lists and plays the power-off sound. */
    public void shutDown(ServerLevel level) {
        if (levels > 0) {
            level.playSound(null, getBlockPos(), SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        kind = null;
        levels = 0;
        BeaconLocations.get(level).remove(getBlockPos());
    }

    /** Every empty block on the visible outer shell of the pyramid and the ring just outside the bottom level catches fire. */
    private void igniteHellfirePyramid(ServerLevel level) {
        if (levels <= 0) return;
        BlockPos b = getBlockPos();
        boolean any = false;
        for (int l = 1; l <= levels; l++) {
            int y = b.getY() + 1 - l;
            for (int x = b.getX() - l; x <= b.getX() + l; x++) {
                any |= igniteIfEmpty(level, x, y, b.getZ() - l);
                any |= igniteIfEmpty(level, x, y, b.getZ() + l);
            }
            for (int z = b.getZ() - (l - 1); z <= b.getZ() + (l - 1); z++) {
                any |= igniteIfEmpty(level, b.getX() - l, y, z);
                any |= igniteIfEmpty(level, b.getX() + l, y, z);
            }
        }
        int l = levels;
        int y = b.getY() - l;
        for (int x = b.getX() - l; x <= b.getX() + l; x++) {
            any |= igniteIfEmpty(level, x, y, b.getZ() - (l + 1));
            any |= igniteIfEmpty(level, x, y, b.getZ() + l + 1);
        }
        for (int z = b.getZ() - l; z <= b.getZ() + l; z++) {
            any |= igniteIfEmpty(level, b.getX() - (l + 1), y, z);
            any |= igniteIfEmpty(level, b.getX() + l + 1, y, z);
        }
        if (any) level.playSound(null, b, SoundEvents.GHAST_SHOOT, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.4F + 0.8F);
    }

    private static boolean igniteIfEmpty(ServerLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        if (!level.getBlockState(p).isAir()) return false;
        level.setBlock(p, Blocks.FIRE.defaultBlockState(), 3); // like BTW: fire without a floor simply burns out
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Levels", levels);
        if (kind != null) tag.putString("Kind", kind.id);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        levels = tag.getInt("Levels");
        kind = tag.contains("Kind") ? BeaconKind.byId(tag.getString("Kind")) : null;
        if (kind == null) levels = 0;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        saveAdditional(t);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
