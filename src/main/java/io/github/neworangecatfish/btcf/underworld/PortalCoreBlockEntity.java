package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import io.github.neworangecatfish.btcf.core.underworld.RitualRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The ritual of the Underworld (Nightmare Mode, elmi2305, MIT): the altar is checked, a Wither Soul starts it, a storm and
 * lightning gather, three waves attack, and when the time is up and the waves are dead a rift opens above the core. Breaking
 * the altar while it runs fails it with a blast that breaks no blocks.
 */
public class PortalCoreBlockEntity extends BlockEntity {
    public enum State {
        INVALID, IDLE, ACTIVE, COMPLETE, FAILED;

        public String messageKey() {
            return "block.btcf.nm_portal_core." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final ResourceLocation STEEL = new ResourceLocation("btcf", "soulforged_steel_block");

    /** Marks the ritual's own mobs, so Nightmare's spawn swaps leave their kind alone and the ritual can count them. */
    public static final String WAVE_TAG = "btcf:ritual_wave";

    public static boolean isWaveMob(Entity entity) {
        return entity.getPersistentData().getBoolean(WAVE_TAG);
    }

    private State state = State.INVALID;
    private int ritualTicks;
    private int failedTicks;
    private int waves;
    private boolean riftOpened;
    private final List<UUID> waveMobs = new ArrayList<>();

    public PortalCoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(UnderworldBlocks.PORTAL_CORE_ENTITY.get(), pos, blockState);
    }

    public State state() {
        return state;
    }

    public int ritualTicks() {
        return ritualTicks;
    }

    public List<UUID> waveMobs() {
        return List.copyOf(waveMobs);
    }

    /** True when the soulforged steel stands around the core and the sky is open above it. */
    public static boolean altarStands(Level level, BlockPos core) {
        for (int[] o : RitualRules.steelOffsets()) {
            BlockState at = level.getBlockState(core.offset(o[0], o[1], o[2]));
            if (!STEEL.equals(ForgeRegistries.BLOCKS.getKey(at.getBlock()))) {
                return false;
            }
        }
        return level.canSeeSky(core.above());
    }

    /** Takes a Wither Soul when the altar waits for one. The caller removes it from the stack. */
    public boolean insert(ServerLevel level, ItemStack stack) {
        if (state != State.IDLE || !NightmareState.enabled() || !stack.is(NightmareItems.WITHER_SOUL.get())
                || !altarStands(level, worldPosition)) {
            return false;
        }
        ritualTicks = 0;
        waves = 0;
        riftOpened = false;
        waveMobs.clear();
        to(level, State.ACTIVE);
        storm(level);
        return true;
    }

    public void onRemoved(ServerLevel level) {
        if (state == State.ACTIVE) {
            discardWaves(level);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState blockState, BlockEntity be) {
        if (!blockState.getValue(PortalCoreBlock.FILLED)) {
            return;
        }
        RandomSource random = level.random;
        // a column of light up to the gathering storm
        for (int i = 0; i < 4; i++) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1 + random.nextDouble() * RitualRules.BLOB_HEIGHT,
                    pos.getZ() + 0.5, 0.0, 0.05, 0.0);
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + RitualRules.BLOB_HEIGHT, pos.getZ() + 0.5,
                    random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, BlockEntity be) {
        if (be instanceof PortalCoreBlockEntity core && level instanceof ServerLevel server) {
            core.tick(server);
        }
    }

    public void tick(ServerLevel level) {
        boolean check = level.getGameTime() % RitualRules.CHECK_INTERVAL == 0;
        switch (state) {
            case INVALID -> {
                if (check && altarStands(level, worldPosition)) {
                    to(level, State.IDLE);
                }
            }
            case IDLE -> {
                if (check && !altarStands(level, worldPosition)) {
                    to(level, State.INVALID);
                }
            }
            case ACTIVE -> {
                // wave mobs that are not loaded yet would count as dead, so the ritual waits for them
                if (wavesLoaded(level)) {
                    ritual(level, check);
                }
            }
            case FAILED -> {
                if (++failedTicks >= RitualRules.FAILED_COOLDOWN) {
                    failedTicks = 0;
                    to(level, State.INVALID);
                }
            }
            case COMPLETE -> {
                if (!riftOpened) {
                    openRift(level);
                }
            }
        }
    }

    /** True when the entities of every chunk a wave can stand in are there. */
    private boolean wavesLoaded(ServerLevel level) {
        int reach = (int) Math.ceil(RitualRules.WAVE_MIN_RADIUS + RitualRules.WAVE_RADIUS_SPREAD) + 16;
        for (int x = (worldPosition.getX() - reach) >> 4; x <= (worldPosition.getX() + reach) >> 4; x++) {
            for (int z = (worldPosition.getZ() - reach) >> 4; z <= (worldPosition.getZ() + reach) >> 4; z++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A second before the rift opens, everyone near closes their eyes. */
    private void blink(ServerLevel level) {
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(32.0))) {
            BtcfNetwork.sendCue(p, BtcfNetwork.ClientCue.BLINK, 0, 0);
            p.playNotifySound(SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 0.5F, 0.405F);
        }
    }

    private void ritual(ServerLevel level, boolean check) {
        if (check && !altarStands(level, worldPosition)) {
            fail(level);
            return;
        }
        if (ritualTicks % 80 == 0) {
            storm(level);
        }
        if (ritualTicks % 55 == 0) {
            lightning(level);
        }
        ritualTicks++;
        if (ritualTicks + 20 == RitualRules.DURATION) {
            blink(level);
        }
        if (RitualRules.waveDue(waves, ritualTicks)) {
            spawnWave(level);
        }
        if (RitualRules.complete(ritualTicks, livingWaveMobs(level))) {
            waveMobs.clear();
            to(level, State.COMPLETE);
            level.playSound(null, worldPosition, SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 0.5F, 0.405F);
            openRift(level);
        }
        setChanged();
    }

    private void storm(ServerLevel level) {
        if (!level.isThundering()) {
            level.setWeatherParameters(0, RitualRules.DURATION * 2, true, true);
        }
    }

    private void lightning(ServerLevel level) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(worldPosition.getX() + level.random.nextInt(7) - 3 + 0.5, worldPosition.getY(),
                    worldPosition.getZ() + level.random.nextInt(7) - 3 + 0.5);
            level.addFreshEntity(bolt);
        }
    }

    private void spawnWave(ServerLevel level) {
        EntityType<?>[] kinds = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER};
        int count = RitualRules.waveSize(waves);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count + level.random.nextDouble() * 0.35;
            double radius = RitualRules.WAVE_MIN_RADIUS + level.random.nextDouble() * RitualRules.WAVE_RADIUS_SPREAD;
            int x = (int) Math.floor(worldPosition.getX() + 0.5 + Math.cos(angle) * radius);
            int z = (int) Math.floor(worldPosition.getZ() + 0.5 + Math.sin(angle) * radius);
            int y = Math.max(worldPosition.getY() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
            Entity made = kinds[(waves + i) % kinds.length].create(level);
            if (made instanceof Mob mob) {
                mob.getPersistentData().putBoolean(WAVE_TAG, true);
                mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(mob, level,
                        level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
                mob.setPersistenceRequired();
                if (level.addFreshEntity(mob)) {
                    waveMobs.add(mob.getUUID());
                }
            }
        }
        waves++;
    }

    private int livingWaveMobs(ServerLevel level) {
        int alive = 0;
        for (UUID id : waveMobs) {
            Entity entity = level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private void discardWaves(ServerLevel level) {
        for (UUID id : waveMobs) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        waveMobs.clear();
    }

    private void fail(ServerLevel level) {
        discardWaves(level);
        failedTicks = 0;
        to(level, State.FAILED);
        level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 2.0F,
                Level.ExplosionInteraction.NONE);
    }

    private void openRift(ServerLevel level) {
        RiftEntity rift = UnderworldBlocks.RIFT.get().create(level);
        if (rift != null) {
            rift.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5);
            level.addFreshEntity(rift);
            riftOpened = true;
            setChanged();
        }
    }

    private void to(ServerLevel level, State next) {
        state = next;
        setChanged();
        boolean filled = next == State.ACTIVE || next == State.COMPLETE;
        BlockState at = level.getBlockState(worldPosition);
        if (at.getBlock() instanceof PortalCoreBlock && at.getValue(PortalCoreBlock.FILLED) != filled) {
            level.setBlock(worldPosition, at.setValue(PortalCoreBlock.FILLED, filled), 3);
        }
    }

    /** Test seam: jump to a point of the running ritual. */
    public void skipTo(int ticks, int spawnedWaves) {
        ritualTicks = ticks;
        waves = spawnedWaves;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("State", state.name());
        tag.putInt("RitualTicks", ritualTicks);
        tag.putInt("FailedTicks", failedTicks);
        tag.putInt("Waves", waves);
        tag.putBoolean("RiftOpened", riftOpened);
        ListTag mobs = new ListTag();
        waveMobs.forEach(id -> mobs.add(NbtUtils.createUUID(id)));
        tag.put("WaveMobs", mobs);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        state = State.INVALID;
        for (State s : State.values()) {
            if (s.name().equals(tag.getString("State"))) {
                state = s;
            }
        }
        ritualTicks = tag.getInt("RitualTicks");
        failedTicks = tag.getInt("FailedTicks");
        waves = tag.getInt("Waves");
        riftOpened = tag.getBoolean("RiftOpened");
        waveMobs.clear();
        for (Tag id : tag.getList("WaveMobs", Tag.TAG_INT_ARRAY)) {
            waveMobs.add(NbtUtils.loadUUID(id));
        }
    }
}
