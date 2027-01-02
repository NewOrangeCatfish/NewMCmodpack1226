package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.bloodwither.BloodWitherRules;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Bloodwither, final boss of Nightmare Mode (idea, numbers and attack list from Nightmare Mode 1.1.6 by elmi2305, MIT; new
 * code, see {@link BloodWitherRules} for the numbers). It is a Wither with 500 health in three phases that hides in the sky above a
 * 60 by 60 obsidian arena and uses nine attacks: anvils, TNT, lightning, a horde, falling crystals on chickens, a dragon, blazes,
 * Wither Minions and a skull laser. Drops the Star of the Blood God and a water bucket.
 *
 * <p>Differences from the original (all inferred from the port, not measured in a game): the hunting skulls of the heads come from
 * the vanilla Wither, the lightning telegraph is particles and a sound instead of 80 explosions a tick, the summoned dragon is the
 * vanilla one set to strafe the player and is removed quietly when it would die, and there is no music or leave-game block.
 */
public class BloodWither extends WitherBoss {
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(BloodWither.class, EntityDataSerializers.INT);

    /** Skulls fired by the laser attack carry this tag (50 damage instead of 15). */
    public static final String LASER_TAG = "btcf_bw_laser";
    /** Entities the Wither made for the fight; the dragon among them is never counted as the real Ender Dragon. */
    public static final String SUMMON_TAG = "btcf_bw_summon";

    private static final Set<BloodWither> ACTIVE = ConcurrentHashMap.newKeySet();

    private int baseAttackInterval = BloodWitherRules.BASE_ATTACK_INTERVAL;
    private int attackCycle;
    private int witherAttack;
    private int passivityDuration = -1;
    private double verticalOffset = 5.0;
    private boolean activity;
    private final List<Entity> tracked = new ArrayList<>();
    private final List<Entity> crystalHeads = new ArrayList<>();
    private final List<FallingBlockEntity> anvils = new ArrayList<>();
    private Player playerTarget;
    private double lastTargetX;
    private double lastTargetZ;
    private double deltaX;
    private double deltaZ;
    private final double[] lightningX = new double[BloodWitherRules.LIGHTNING_SPOTS];
    private final double[] lightningZ = new double[BloodWitherRules.LIGHTNING_SPOTS];
    private final boolean[] lightningSet = new boolean[BloodWitherRules.LIGHTNING_SPOTS];
    private int[] origin;
    private long previousWorldTime = -1;
    private boolean crystalStorm;
    private int reviveTimer;
    private int currentAttack;
    private int currentDelay;
    private boolean currentSummoning;
    private int currentPassivity;
    private boolean laser;
    private int laserIndex;
    private int laserDirection = 1;
    private int arenaHalf = BloodWitherRules.ARENA_SIZE / 2;
    private int[] arenaOrder;
    private boolean lastMayBuild = true;
    /** Tests switch the time jump off so the world clock stays put. */
    public boolean changesTime = true;
    /** Tests switch the random scattered mobs off. */
    public boolean scatters = true;

    public BloodWither(EntityType<? extends WitherBoss> type, Level level) {
        super(type, level);
        this.xpReward = BloodWitherRules.XP_REWARD;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return WitherBoss.createAttributes()
                .add(Attributes.MAX_HEALTH, BloodWitherRules.MAX_HEALTH)
                .add(Attributes.ARMOR, BloodWitherRules.ARMOR);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 0);
    }

    public int phase() {
        return this.entityData.get(DATA_PHASE);
    }

    private void setPhase(int phase) {
        this.entityData.set(DATA_PHASE, phase);
    }

    /** True while a Bloodwither fight is on (a Wither with a living target): anvils drop nothing and dropped items burn. */
    public static boolean isBossActive() {
        return !ACTIVE.isEmpty();
    }

    /** True when a fight is on in this level. */
    public static boolean isBossActive(net.minecraft.world.level.Level level) {
        return ACTIVE.stream().anyMatch(w -> w.level() == level);
    }

    /** True when a fight is on within {@code range} blocks of a spot of this level. */
    public static boolean isBossNear(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 at, double range) {
        return ACTIVE.stream().anyMatch(w -> w.level() == level && w.position().distanceToSqr(at) <= range * range);
    }

    /** Is a fight going on within {@code range} blocks of this spot, whatever the height? */
    public static boolean isBossAbove(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 at, double range) {
        return ACTIVE.stream().anyMatch(w -> w.level() == level
                && Math.abs(w.getX() - at.x) <= range && Math.abs(w.getZ() - at.z) <= range);
    }

    public static void markActive(BloodWither wither) {
        ACTIVE.add(wither);
    }

    /** A server that stops takes its fights with it. */
    public static void clearActive() {
        ACTIVE.clear();
    }

    /** Chunk unload does not call {@link #remove}, so the fight has to end here as well. */
    @Override
    public void onRemovedFromWorld() {
        ACTIVE.remove(this);
        giveBackBuilding();
        super.onRemovedFromWorld();
    }

    public static boolean isBlood(Entity e) {
        return e instanceof BloodWither;
    }

    public boolean isActive() {
        return activity;
    }

    public int[] origin() {
        return origin;
    }

    public List<Entity> trackedEntities() {
        return tracked;
    }

    public int reviveTimer() {
        return reviveTimer;
    }

    public int attackInterval() {
        return baseAttackInterval;
    }

    public int currentAttack() {
        return currentAttack;
    }

    public boolean doingLaser() {
        return laser;
    }

    public Player playerTarget() {
        return playerTarget;
    }

    public void setPlayerTarget(Player p) {
        this.playerTarget = p;
    }

    public void setOrigin(int x, int y, int z) {
        this.origin = new int[] {x, y, z};
    }

    /** The arena is 60 by 60 in the game; tests make it smaller. */
    public void setArenaSize(int size) {
        this.arenaHalf = size / 2;
        this.arenaOrder = null;
    }

    // ---- test hooks ----

    /** Makes the Wither hittable and active without running the intro. */
    public void wake() {
        this.activity = true;
    }

    public void setPhaseForTest(int phase) {
        setPhase(phase);
    }

    /** Arms an attack so that the next {@link #tickBoss} runs it: the attack counter jumps to its trigger value. */
    public void forceAttack(int index, int passivity, int revive) {
        this.currentAttack = index;
        this.reviveTimer = revive;
        setAttackDetails(index, true);
        this.witherAttack = BloodWitherRules.cycleLength(this.baseAttackInterval) - 1;
        this.passivityDuration = passivity;
    }

    public int passivityLeft() {
        return this.passivityDuration;
    }

    public boolean crystalStormOn() {
        return this.crystalStorm;
    }

    public boolean engagedForTest() {
        engage();
        return this.activity;
    }

    // ---- summoning ----

    /** Calls the Bloodwither at a spot: it hangs at {@code y}, its arena floor is laid below it. Players near the spot are moved onto the first platform. */
    public static BloodWither summon(ServerLevel level, int x, int y, int z, boolean movePlayers) {
        return summon(level, x, y, z, movePlayers ? new BlockPos(x, y, z) : null, BloodWitherRules.ARENA_SIZE);
    }

    /** As above; players within 25 blocks of {@code callers} (where the ritual was built) are pulled up to the arena. */
    public static BloodWither summonFrom(ServerLevel level, int x, int y, int z, BlockPos callers) {
        return summon(level, x, y, z, callers, BloodWitherRules.ARENA_SIZE);
    }

    public static BloodWither summon(ServerLevel level, int x, int y, int z, boolean movePlayers, int arenaSize) {
        return summon(level, x, y, z, movePlayers ? new BlockPos(x, y, z) : null, arenaSize);
    }

    private static BloodWither summon(ServerLevel level, int x, int y, int z, BlockPos callers, int arenaSize) {
        BloodWither w = BloodWitherMobs.BLOOD_WITHER.get().create(level);
        if (w == null) {
            return null;
        }
        w.setArenaSize(arenaSize);
        w.moveTo(x + 0.25, y, z + 0.5, 0.0F, 0.0F);
        w.setOrigin(x, y, z);
        w.beginIntro();
        WorldProgressData data = WorldProgressData.get(level.getServer());
        if (!data.endReached) {
            data.endReached = true; // the source counts the summon as the End having been reached
            data.setDirty();
        }
        level.addFreshEntity(w);
        w.firstPlatform(level, callers);
        return w;
    }

    /** A boss that arrives by spawn egg or command starts the same intro as a summoned one. */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor accessor, net.minecraft.world.DifficultyInstance difficulty,
                                                                   MobSpawnType type, net.minecraft.world.entity.SpawnGroupData data, CompoundTag tag) {
        var result = super.finalizeSpawn(accessor, difficulty, type, data, tag);
        if (this.origin == null) {
            setOrigin(this.getBlockX(), this.getBlockY(), this.getBlockZ());
            beginIntro();
            firstPlatform(accessor.getLevel(), null);
        }
        return result;
    }

    public void beginIntro() {
        this.setInvulnerableTicks(BloodWitherRules.INTRO_TICKS);
        this.setHealth(this.getMaxHealth() / 16.0F);
    }

    /** The source measures 25 blocks from the ritual itself, not from the arena 200 blocks up. */
    public static boolean pulledUp(net.minecraft.world.phys.Vec3 player, BlockPos callers) {
        return player.distanceToSqr(callers.getX(), callers.getY(), callers.getZ()) < 625;
    }

    private void firstPlatform(ServerLevel level, BlockPos callers) {
        int x = origin[0];
        int y = origin[1];
        int z = origin[2];
        if (callers != null) {
            for (ServerPlayer p : level.players()) {
                if (pulledUp(p.position(), callers)) {
                    p.teleportTo(level, x + 0.5, y + 1, z - 10, p.getYRot(), p.getXRot());
                }
            }
        }
        for (int i = x - 2; i < x + 3; i++) {
            for (int j = z - 1; j < z + 2; j++) {
                level.setBlock(new BlockPos(i, y - 1, j), floorBlock(level), 3);
            }
        }
        for (int i = x - 1; i < x + 2; i++) {
            for (int j = z - 12; j < z - 9; j++) {
                level.setBlock(new BlockPos(i, y - 1, j), floorBlock(level), 3);
            }
        }
    }

    private static BlockState floorBlock(Level level) {
        return level.random.nextBoolean() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState();
    }

    // ---- being hit ----

    @Override
    public boolean isPowered() {
        return phase() == 2;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && this.activity && (this.getInvulnerableTicks() <= 0 || this.isPowered());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.activity && target instanceof Player && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.activity || this.level().isClientSide) {
            return false;
        }
        boolean armored = this.isPowered();
        amount = BloodWitherRules.damage(amount, armored);
        if (BloodWitherRules.advancesPhase(phase(), this.getHealth(), amount)) {
            nextPhase();
            return false;
        }
        return super.hurt(source, amount);
    }

    private void nextPhase() {
        setPhase(phase() + 1);
        this.reviveTimer = BloodWitherRules.REVIVE_TICKS;
        this.heal(BloodWitherRules.REVIVE_INSTANT_HEAL);
        if (phase() == 1) {
            setToNextBloodMoonOrEclipse();
        }
        setAttackDetails(BloodWitherRules.REVIVE_ATTACK, true);
        this.baseAttackInterval = BloodWitherRules.intervalAfterPhase(this.baseAttackInterval, phase());
        this.witherAttack = BloodWitherRules.attackCounterAfterPhase(this.baseAttackInterval);
        this.level().playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 3.0F, 0.6F);
    }

    // ---- the tick ----

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) this.level();
        if (!NightmareState.enabled()) {
            this.discard();
            return;
        }
        this.setNoGravity(true);
        if (this.origin == null) {
            this.origin = new int[] {this.getBlockX(), this.getBlockY(), this.getBlockZ()};
        }
        tickBoss(level);
        if (this.getInvulnerableTicks() > 0) {
            introStep(level, this.getInvulnerableTicks() - 1);
        } else {
            // the middle head shoots through the Wither's own ranged goal once it has a target
            this.setTarget(this.activity ? this.playerTarget : null);
        }
        super.customServerAiStep();
    }

    /** One tick of the intro with {@code left} ticks to go: lays the floor, strikes the telegraph lightning, heals. */
    public void introStep(ServerLevel level, int left) {
        int[] order = arenaOrder();
        int cells = order.length;
        if (BloodWitherRules.laysFloor(left)) {
            int[] slice = BloodWitherRules.floorSlice(left, cells);
            int size = this.arenaHalf * 2;
            int bx = origin[0] - this.arenaHalf;
            int bz = origin[2] + this.arenaHalf;
            for (int b = slice[0]; b < slice[1]; b++) {
                int local = order[b];
                level.setBlock(new BlockPos(bx + local % size, origin[1] - 1, bz - local / size), floorBlock(level), 2);
            }
        }
        if (left == 30) {
            lightning(level, this.getX(), this.getY() + 1, this.getZ(), true);
        } else if (left == 15) {
            lightning(level, this.getX() + 3, this.getY() + 1, this.getZ(), true);
            lightning(level, this.getX() - 3, this.getY() + 1, this.getZ(), true);
            lightning(level, this.getX(), this.getY() + 1, this.getZ() + 3, true);
            lightning(level, this.getX(), this.getY() + 1, this.getZ() - 3, true);
        }
        if (this.tickCount % 8 == 0) {
            this.heal(20.0F);
        }
    }

    private int[] arenaOrder() {
        if (this.arenaOrder == null) {
            this.arenaOrder = BloodWitherRules.arenaOrder(this.arenaHalf * 2);
        }
        return this.arenaOrder;
    }

    /** One tick of the fight logic. Public so a test can drive it. */
    public void tickBoss(ServerLevel level) {
        if (this.playerTarget == null || !this.playerTarget.isAlive() || this.playerTarget.isRemoved()) {
            this.playerTarget = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 40.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        }
        if (this.playerTarget == null) {
            ACTIVE.remove(this);
            return;
        }
        markActive(this);
        boolean intro = this.getInvulnerableTicks() > 0;

        if (this.reviveTimer == 0 && this.passivityDuration == -1 && this.tracked.isEmpty()
                && BloodWitherRules.announcesAttack(this.tickCount, this.baseAttackInterval)) {
            this.currentAttack = BloodWitherRules.pickAttack(this.currentAttack, this.random::nextInt);
            setAttackDetails(this.currentAttack, true);
            if (this.random.nextInt(4) == 0) {
                setToNextBloodMoonOrEclipse();
            }
        }

        if (this.scatters && this.tickCount % 120 == 0 && this.activity && !intro && this.random.nextInt(8) == 0) {
            int weight = BloodWitherRules.scatterWeight(this.random.nextInt(BloodWitherRules.scatterWeightBound(phase())), phase(), this.tickCount);
            spawnScatteredMobs(level, weight);
            if (weight > 100) {
                spawnScatteredMobs(level, weight);
            }
        }

        setMayBuild(this.activity);
        if (BloodWitherRules.attackDue(this.witherAttack, this.baseAttackInterval)) {
            if (this.passivityDuration == -1) {
                this.passivityDuration = this.currentPassivity;
            }
            if (this.currentAttack == 8) {
                executeAttack(this.currentAttack, this.currentDelay);
                managePassivity(level, false);
            } else if (this.currentSummoning) {
                executeAttack(this.currentAttack, this.currentDelay);
                managePassivity(level, true);
            } else {
                managePassivity(level, false);
                executeAttack(this.currentAttack, this.currentDelay);
            }
        } else {
            this.witherAttack = (this.witherAttack + 1) % 3000;
            this.activity = true;
            this.attackCycle = 0;
        }
        cleanAnvils(level);

        if (!intro) {
            move();
        }
    }

    private void move() {
        Player target = this.playerTarget;
        boolean armored = this.isPowered();
        Vec3 m = this.getDeltaMovement();
        double mx = m.x;
        double my = m.y * 0.6;
        double mz = m.z;
        if ((this.getY() < target.getY() || ((!this.activity || !armored) && this.getY() < target.getY() + this.verticalOffset)) && !this.laser) {
            if (my < 0.0) {
                my = 0.0;
            }
            my += (0.5 - my) * 0.6;
        }
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq > 9.0 && this.activity && !this.laser) {
            double dist = Math.sqrt(distSq);
            mx += (dx / dist * 0.5 - mx) * 0.6;
            mz += (dz / dist * 0.5 - mz) * 0.6;
        }
        this.setDeltaMovement(mx, my, mz);
        if (distSq > 1000 && !this.activity && this.tracked.isEmpty() && !this.laser) {
            this.teleportTo(target.getX(), this.origin[1] + 10, target.getZ());
        }
        if (!this.tracked.isEmpty() || this.laser) {
            moveTowardOrigin();
        }
    }

    private void moveTowardOrigin() {
        double dx = this.origin[0] - this.getX();
        double dz = this.origin[2] - this.getZ();
        double dy = (this.origin[1] - 4) - this.getY();
        double distSq = dx * dx + dz * dz;
        if (distSq > 2) {
            double dist = Math.sqrt(distSq);
            Vec3 m = this.getDeltaMovement();
            double my = m.y;
            if (this.laser) {
                my += (dy / dist * 0.5 - my) * 0.2;
            }
            this.setDeltaMovement(m.x + (dx / dist * 0.5 - m.x) * 0.2, my, m.z + (dz / dist * 0.5 - m.z) * 0.2);
        }
    }

    private void setMayBuild(boolean may) {
        if (this.playerTarget != null && may != this.lastMayBuild) {
            this.lastMayBuild = may;
            this.playerTarget.getAbilities().mayBuild = may;
            if (this.playerTarget instanceof ServerPlayer sp && sp.connection != null) {
                sp.onUpdateAbilities();
            }
        }
    }

    // ---- passivity, reviving ----

    private void engage() {
        this.witherAttack += 1;
        this.passivityDuration = -1;
        this.activity = true;
        this.setInvisible(false);
        this.laser = false;
        this.verticalOffset = 5.0;
        if (this.previousWorldTime >= 0 && this.level() instanceof ServerLevel sl) {
            sl.setDayTime(this.previousWorldTime);
            this.previousWorldTime = -1;
        }
    }

    private void disengage() {
        this.activity = false;
        this.setInvisible(true);
        this.verticalOffset = this.laser ? -4 : 10.0;
    }

    private void managePassivity(ServerLevel level, boolean summoning) {
        if (this.reviveTimer > 0) {
            this.reviveTimer--;
            this.heal(2.0F);
            if (this.playerTarget != null) {
                var event = BloodWitherRules.reviveEvent(phase(), this.reviveTimer, hasGoodEffects(this.playerTarget), hasGapples(this.playerTarget));
                switch (event) {
                    case POTION_WARNING -> say("potion_warning");
                    case LEARN_FIGHT -> say("learn_fight");
                    case POTION_WIPE -> wipePotions(this.playerTarget);
                    case GAPPLE_NOTICE -> say("gapple_notice");
                    case GAPPLE_PLAN -> say("gapple_plan");
                    case GAPPLE_EJECT -> ejectGapples(this.playerTarget);
                    default -> {
                    }
                }
            }
        }
        if (summoning) {
            disengage();
            manageTracked(level);
            if (this.crystalStorm) {
                crystalStormTick(level);
            }
            if (this.tracked.isEmpty()) {
                engage();
            }
        } else if (this.passivityDuration > 0) {
            this.passivityDuration--;
            disengage();
        } else {
            engage();
        }
    }

    private void say(String key) {
        if (this.playerTarget != null) {
            this.playerTarget.sendSystemMessage(Component.translatable("bosses.btcf.bloodwither." + key).withStyle(ChatFormatting.RED));
        }
    }

    private static final List<MobEffect> GOOD = List.of(MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE, MobEffects.DIG_SPEED,
            MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED, MobEffects.HEALTH_BOOST, MobEffects.ABSORPTION,
            MobEffects.SATURATION);

    private static boolean hasGoodEffects(Player p) {
        return GOOD.stream().anyMatch(p::hasEffect);
    }

    private static void wipePotions(Player p) {
        GOOD.forEach(p::removeEffect);
    }

    private static boolean isGapple(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    private static boolean hasGapples(Player p) {
        return p.getInventory().items.stream().anyMatch(BloodWither::isGapple);
    }

    private static void ejectGapples(Player p) {
        var items = p.getInventory().items;
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (isGapple(s)) {
                p.drop(s.copy(), false);
                items.set(i, ItemStack.EMPTY);
            }
        }
    }

    // ---- tracked entities and the crystal storm ----

    private void manageTracked(ServerLevel level) {
        for (int i = 0; i < this.tracked.size(); i++) {
            Entity e = this.tracked.get(i);
            if (e.getY() < this.origin[1] - 1 && !e.noPhysics) {
                e.moveTo(this.origin[0], this.origin[1], this.origin[2], e.getYRot(), e.getXRot());
            }
            if (e.isRemoved() || !e.isAlive()) {
                this.tracked.remove(i);
                break;
            }
            if (e instanceof EnderDragon dragon) {
                if (phase() > 0 && this.random.nextInt(6) == 0) {
                    dragon.heal(1.0F);
                }
                if (this.tickCount % 20 == 0) {
                    steerDragon(dragon);
                }
            }
        }
    }

    private void steerDragon(EnderDragon dragon) {
        var manager = dragon.getPhaseManager();
        if (dragon.distanceToSqr(this) > 1600) {
            manager.setPhase(EnderDragonPhase.CHARGING_PLAYER);
            manager.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(new Vec3(this.origin[0], this.origin[1], this.origin[2]));
        } else if (this.playerTarget != null && manager.getCurrentPhase().getPhase() != EnderDragonPhase.STRAFE_PLAYER
                && manager.getCurrentPhase().getPhase() != EnderDragonPhase.CHARGING_PLAYER) {
            manager.setPhase(EnderDragonPhase.STRAFE_PLAYER);
            manager.getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(this.playerTarget);
        }
    }

    private void crystalStormTick(ServerLevel level) {
        int o0 = this.origin[0];
        int o1 = this.origin[1];
        int o2 = this.origin[2];
        if (BloodWitherRules.stormSpawns(this.tracked.size(), phase(), this.passivityDuration)) {
            FallingChicken chicken = BloodWitherMobs.FALLING_CHICKEN.get().create(level);
            EndCrystal crystal = EntityType.END_CRYSTAL.create(level);
            if (chicken != null && crystal != null) {
                double x = o0 + (this.random.nextBoolean() ? -1 : 1) * (this.random.nextInt(28) + 2);
                double y = o1 + 10 + this.random.nextInt(30) * 1.66;
                double z = o2 + (this.random.nextBoolean() ? -1 : 1) * this.random.nextInt(28) + 2;
                chicken.moveTo(x, y, z, 0.0F, 0.0F);
                crystal.moveTo(x, y, z, 0.0F, 0.0F);
                chicken.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
                chicken.noPhysics = true;
                chicken.getPersistentData().putBoolean(SUMMON_TAG, true);
                level.addFreshEntity(crystal);
                this.tracked.add(chicken);
                level.addFreshEntity(chicken);
                crystal.startRiding(chicken, true);
            }
        }
        boolean clear = BloodWitherRules.stormClears(this.passivityDuration);
        if (!clear && this.passivityDuration % 120 == 0) {
            for (int z = 0; z < 2 && summonCrystalHead(level, o0 + this.random.nextInt(20) + 10, o1 + 1, o2 + this.random.nextInt(20) + 10); z++) {
                // two heads a time, stop at the first that fails
            }
        }
        var iterator = this.tracked.iterator();
        while (iterator.hasNext()) {
            Entity e = iterator.next();
            if (clear) {
                popRider(e);
                e.discard();
                continue;
            }
            if (e.getY() <= o1 || e.isRemoved()) {
                if (e.getFirstPassenger() == null) {
                    e.discard();
                } else {
                    popRider(e);
                }
                iterator.remove();
            }
        }
        if (clear) {
            this.tracked.clear();
            this.crystalStorm = false;
        }
        if (this.passivityDuration > 0) {
            this.passivityDuration--;
            disengage();
        } else {
            engage();
        }
    }

    private void popRider(Entity carrier) {
        Entity rider = carrier.getFirstPassenger();
        if (rider != null) {
            rider.hurt(this.level().damageSources().generic(), 10.0F);
        }
    }

    private boolean summonCrystalHead(ServerLevel level, int x, int y, int z) {
        if (level.getNearestPlayer(x, y, z, 4.0, false) != null) {
            return false;
        }
        Zombie head = EntityType.ZOMBIE.create(level);
        EndCrystal crystal = EntityType.END_CRYSTAL.create(level);
        if (head == null || crystal == null) {
            return false;
        }
        crystal.moveTo(x, y, z, this.getYRot(), this.getXRot());
        head.moveTo(x, y, z, this.getYRot(), this.getXRot());
        level.addFreshEntity(crystal);
        level.addFreshEntity(head);
        crystal.startRiding(head, true);
        head.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.WITHER_SKELETON_SKULL));
        head.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        head.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, black(Items.LEATHER_BOOTS));
        head.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, black(Items.LEATHER_LEGGINGS));
        head.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, black(Items.LEATHER_CHESTPLATE));
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            head.setDropChance(slot, 0.0F);
        }
        head.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.38);
        head.setPersistenceRequired();
        head.getPersistentData().putBoolean(SUMMON_TAG, true);
        Player nearest = level.getNearestPlayer(head, 40.0);
        if (nearest != null) {
            head.setTarget(nearest);
        }
        this.crystalHeads.add(head);
        this.crystalHeads.add(crystal);
        return true;
    }

    private static ItemStack black(net.minecraft.world.item.Item item) {
        ItemStack s = new ItemStack(item);
        ((DyeableLeatherItem) item).setColor(s, 0x101010);
        return s;
    }

    // ---- attacks ----

    private void setAttackDetails(int index, boolean notSafetyCheck) {
        var d = BloodWitherRules.details(index, phase(), this.reviveTimer);
        if (index == 2 && notSafetyCheck) {
            this.attackCycle = 0;
        }
        if (index == 8 && notSafetyCheck) {
            this.laser = false;
            this.laserIndex = 0;
        }
        if (index == BloodWitherRules.REVIVE_ATTACK && !notSafetyCheck) {
            return;
        }
        this.currentDelay = d.delayBetween();
        this.currentSummoning = d.summoning();
        this.currentPassivity = d.passivity();
    }

    /** Test hook: start attack {@code index} the way the countdown does. */
    public void startAttack(int index) {
        this.currentAttack = index;
        setAttackDetails(index, true);
    }

    /** Runs one action of an attack. Public so tests can fire each attack. */
    public void executeAttack(int index, int delay) {
        Player player = this.playerTarget;
        setAttackDetails(index, false);
        if (player == null || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        updateDeltas(player);
        boolean check = delay == -1 || this.tickCount % delay == 0;
        if (!check) {
            return;
        }
        int phase = phase();
        int oy = this.origin[1];
        switch (index) {
            case 0 -> {
                if (player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && player.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() < 10) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                }
                for (int i = -1 - phase; i < 2 + phase; i++) {
                    for (int j = -1; j < 2; j++) {
                        double x = player.getX() + i + this.random.nextInt(4);
                        double y = player.getY() + 20;
                        double z = player.getZ() + j + this.random.nextInt(4);
                        int bx = (int) (x + this.deltaX * BloodWitherRules.ANVIL_LEAD_TICKS);
                        int bz = (int) (z + this.deltaZ * BloodWitherRules.ANVIL_LEAD_TICKS);
                        dropAnvil(level, new BlockPos(bx, (int) y, bz));
                        dropAnvil(level, new BlockPos(bx, (int) y + 1, bz));
                    }
                }
                if (phase != 0 && (this.tickCount + 5) % 3 != 0) {
                    dropTnt(level, player, 1.5);
                }
            }
            case 1 -> dropTnt(level, player, 1.4);
            case 2 -> lightningAttack(level);
            case 3 -> horde(level, player);
            case 4 -> this.crystalStorm = this.passivityDuration > 10;
            case 5 -> {
                if (this.tracked.isEmpty()) {
                    EnderDragon dragon = EntityType.ENDER_DRAGON.create(level);
                    if (dragon != null) {
                        dragon.moveTo(this.origin[0], oy + 30, this.origin[2], 0.0F, 0.0F);
                        dragon.getPersistentData().putBoolean(SUMMON_TAG, true);
                        this.tracked.add(dragon);
                        level.addFreshEntity(dragon);
                        dragon.getPhaseManager().setPhase(EnderDragonPhase.STRAFE_PLAYER);
                        dragon.getPhaseManager().getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(player);
                    }
                }
            }
            case 6 -> {
                if (this.tracked.isEmpty()) {
                    double[][] spots = {{5, 5, 0}, {0, 5, 5}, {0, 5, 0}, {-5, 10, 0}, {0, 5, -5}};
                    for (int i = 0; i < spots.length; i++) {
                        Blaze blaze = EntityType.BLAZE.create(level);
                        if (blaze == null) {
                            continue;
                        }
                        blaze.moveTo(this.origin[0] + spots[i][0], oy + spots[i][1], this.origin[2] + spots[i][2], 0.0F, 0.0F);
                        if (i == 2) {
                            blaze.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1000000, 0, false, false));
                        }
                        blaze.setPersistenceRequired();
                        blaze.getPersistentData().putBoolean(SUMMON_TAG, true);
                        if (i != 2 && i != 3) {
                            // the source gives these three the potion Nightmare uses to mark an eclipsed mob
                            blaze.getPersistentData().putBoolean(io.github.neworangecatfish.btcf.nightmare.NightmareMobs.ECLIPSED, true);
                        }
                        this.tracked.add(blaze);
                        level.addFreshEntity(blaze);
                        blaze.setTarget(player);
                    }
                }
            }
            case 7 -> {
                if (this.tracked.isEmpty()) {
                    for (int i = 0; i < BloodWitherRules.golemCount(phase); i++) {
                        WitherMinion golem = BloodWitherMobs.WITHER_MINION.get().create(level);
                        if (golem == null) {
                            continue;
                        }
                        golem.moveTo(this.origin[0] + (this.random.nextBoolean() ? 1 : -1) * this.random.nextInt(20), oy,
                                this.origin[2] + (this.random.nextBoolean() ? 1 : -1) * this.random.nextInt(20), 0.0F, 0.0F);
                        golem.getPersistentData().putBoolean(SUMMON_TAG, true);
                        this.tracked.add(golem);
                        level.addFreshEntity(golem);
                        golem.setTarget(player);
                    }
                }
            }
            case 8 -> {
                this.laserIndex = BloodWitherRules.laserStep(this.laserIndex, phase, this.laserDirection);
                if (this.random.nextInt(BloodWitherRules.laserTurnOdds(phase)) == 0) {
                    this.laserDirection *= -1;
                }
                this.laser = true;
                if (this.distanceToSqr(this.origin[0], oy + 1, this.origin[2]) <= 4.0) {
                    for (int k = 0; k < 4; k++) {
                        laserSkull(level, (this.laserIndex + 90 * k) % 360);
                    }
                } else {
                    moveTowardOrigin();
                }
            }
            default -> {
            }
        }
    }

    private void updateDeltas(Player player) {
        if (player.tickCount % 2 == 0) {
            this.lastTargetX = player.getX();
            this.lastTargetZ = player.getZ();
        } else {
            this.deltaX = player.getX() - this.lastTargetX;
            this.deltaZ = player.getZ() - this.lastTargetZ;
        }
    }

    private void dropAnvil(ServerLevel level, BlockPos pos) {
        FallingBlockEntity anvil = FallingBlockEntity.fall(level, pos, Blocks.ANVIL.defaultBlockState());
        anvil.dropItem = false;
        anvil.setHurtsEntities(2.0F, 40);
        this.anvils.add(anvil);
    }

    /** A landed anvil is removed again (the source drops nothing from anvils during the fight). */
    private void cleanAnvils(ServerLevel level) {
        var it = this.anvils.iterator();
        while (it.hasNext()) {
            FallingBlockEntity a = it.next();
            if (a.isRemoved()) {
                BlockPos p = a.blockPosition();
                for (BlockPos q : new BlockPos[] {p, p.below()}) {
                    if (level.getBlockState(q).is(Blocks.ANVIL) || level.getBlockState(q).is(Blocks.CHIPPED_ANVIL) || level.getBlockState(q).is(Blocks.DAMAGED_ANVIL)) {
                        level.removeBlock(q, false);
                    }
                }
                it.remove();
            }
        }
    }

    private void dropTnt(ServerLevel level, Player player, double fuseFactor) {
        double x = player.getX() + this.random.nextInt(6);
        int y = 8 + this.random.nextInt(10);
        double z = player.getZ() + this.random.nextInt(6);
        int fuse = BloodWitherRules.tntFuseTicks(y);
        PrimedTnt tnt = new PrimedTnt(level, x + this.deltaX * fuse, player.getY() + y, z + this.deltaZ * fuse, this);
        tnt.setFuse((int) (fuse * fuseFactor));
        level.addFreshEntity(tnt);
    }

    private void lightningAttack(ServerLevel level) {
        this.attackCycle += 1;
        int oy = this.origin[1];
        for (int i = 0; i < BloodWitherRules.LIGHTNING_SPOTS; i++) {
            if (!this.lightningSet[i]) {
                this.lightningX[i] = this.origin[0] + BloodWitherRules.lightningOffset(this.random.nextBoolean(), this.random.nextInt(25));
                this.lightningZ[i] = this.origin[2] + BloodWitherRules.lightningOffset(this.random.nextBoolean(), this.random.nextInt(25));
                this.lightningSet[i] = true;
                continue;
            }
            switch (BloodWitherRules.lightningStep(this.attackCycle)) {
                case STRIKE -> lightning(level, this.lightningX[i], oy, this.lightningZ[i], false);
                case CROSS -> {
                    int s = BloodWitherRules.LIGHTNING_SPREAD;
                    for (int ox : new int[] {s, -s}) {
                        for (int oz : new int[] {s, -s}) {
                            lightning(level, this.lightningX[i] + ox, oy, this.lightningZ[i] + oz, false);
                        }
                    }
                    this.lightningSet[i] = false;
                }
                default -> {
                    level.sendParticles(ParticleTypes.EXPLOSION, this.lightningX[i], oy + 10 + (i % 4) * 4, this.lightningZ[i], 3, 0.5, 2.0, 0.5, 0.0);
                    level.playSound(null, BlockPos.containing(this.lightningX[i], oy + 10, this.lightningZ[i]), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.4F, 1.4F);
                }
            }
        }
    }

    private static void lightning(ServerLevel level, double x, double y, double z, boolean visual) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(x, y, z);
            bolt.setVisualOnly(visual);
            level.addFreshEntity(bolt);
        }
    }

    private void horde(ServerLevel level, Player player) {
        for (int i = 0; i < BloodWitherRules.hordeSize(phase()); i++) {
            Mob mob = createHorde(level, BloodWitherRules.horde(this.random.nextInt(69)));
            if (mob == null) {
                continue;
            }
            mob.moveTo(this.origin[0] + this.random.nextInt(20), this.origin[1], this.origin[2] + this.random.nextInt(20), 0.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            mob.setTarget(player);
            level.addFreshEntity(mob);
        }
    }

    private static Mob createHorde(ServerLevel level, BloodWitherRules.Horde kind) {
        EntityType<? extends Mob> type = switch (kind) {
            case ZOMBIE -> EntityType.ZOMBIE;
            case SKELETON -> EntityType.SKELETON;
            case CREEPER -> EntityType.CREEPER;
            case SPIDER -> EntityType.SPIDER;
            case ENDERMAN -> EntityType.ENDERMAN;
            case WITCH -> EntityType.WITCH;
            case BLAZE -> EntityType.BLAZE;
            case SLIME -> EntityType.SLIME;
            case MAGMA_CUBE -> EntityType.MAGMA_CUBE;
            case SHADOW_ZOMBIE -> BtcfMobs.SHADOW_ZOMBIE.get();
            case FIRE_CREEPER -> BtcfMobs.FIRE_CREEPER.get();
            case SILVERFISH -> EntityType.SILVERFISH;
            case PIGLIN -> EntityType.ZOMBIFIED_PIGLIN;
            case MINION -> BloodWitherMobs.WITHER_MINION.get();
            case BLOOD_ZOMBIE -> BtcfMobs.BLOOD_ZOMBIE.get();
        };
        return type.create(level);
    }

    private void laserSkull(ServerLevel level, float yaw) {
        double radians = Math.toRadians(yaw);
        double dx = -Math.sin(radians);
        double dz = Math.cos(radians);
        net.minecraft.world.entity.projectile.WitherSkull skull = new net.minecraft.world.entity.projectile.WitherSkull(level, this, dx, 0.0, dz);
        skull.setPos(this.getX(), this.getY() + 2.0, this.getZ());
        skull.getPersistentData().putBoolean(LASER_TAG, true);
        level.addFreshEntity(skull);
        level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    // ---- scattered mobs ----

    private void spawnScatteredMobs(ServerLevel level, int weightIn) {
        int weight = BloodWitherRules.clampWeight(weightIn);
        int count = BloodWitherRules.scatterCount(weight, this.random.nextInt(BloodWitherRules.scatterCountBoundA(weight)), this.random.nextInt(2));
        for (int i = 0; i < count; i++) {
            int x = this.origin[0] + this.random.nextInt(30) + 10;
            int y = this.origin[1] + 1;
            int z = this.origin[2] + this.random.nextInt(30) + 10;
            Mob mob = pooledMob(level, weight);
            if (mob == null) {
                continue;
            }
            mob.moveTo(x, y, z, 0.0F, 0.0F);
            mob.setPersistenceRequired();
            if (this.playerTarget != null) {
                mob.setTarget(this.playerTarget);
            }
            level.addFreshEntity(mob);
        }
    }

    private Mob pooledMob(ServerLevel level, int weight) {
        var pool = BloodWitherRules.pool(weight);
        var kind = pool.get(this.random.nextInt(pool.size()));
        EntityType<? extends Mob> type = switch (kind) {
            case MINION -> BloodWitherMobs.WITHER_MINION.get();
            case ZOMBIE -> EntityType.ZOMBIE;
            case SHADOW_ZOMBIE -> BtcfMobs.SHADOW_ZOMBIE.get();
            case CREEPER -> EntityType.CREEPER;
            case SKELETON -> EntityType.SKELETON;
            case SPIDER -> EntityType.SPIDER;
            case LIGHTNING_CREEPER -> BtcfMobs.LIGHTNING_CREEPER.get();
            case FIRE_CREEPER -> BtcfMobs.FIRE_CREEPER.get();
            case BLOOD_ZOMBIE -> BtcfMobs.BLOOD_ZOMBIE.get();
            case CAVE_SPIDER -> EntityType.CAVE_SPIDER;
            case OBSIDIAN_CREEPER -> BtcfMobs.OBSIDIAN_CREEPER.get();
            case WITCH -> EntityType.WITCH;
            case BLAZE -> EntityType.BLAZE;
            case PIGLIN -> EntityType.ZOMBIFIED_PIGLIN;
            case JUNGLE_SPIDER -> BtcfMobs.JUNGLE_SPIDER.get();
            case NITRO_CREEPER -> BtcfMobs.NITRO_CREEPER.get();
        };
        Mob mob = type.create(level);
        if (mob == null) {
            return null;
        }
        if (this.random.nextInt(weight) > 20) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 10000, 2));
        }
        if (this.random.nextInt(weight) > 40) {
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 10000, this.random.nextInt(2)));
        }
        mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10000, this.random.nextInt(2)));
        return mob;
    }

    // ---- time ----

    /** One time in four the night jumps to the next Blood Moon, else to the next solar eclipse, unless one is on already. */
    public void setToNextBloodMoonOrEclipse() {
        if (!this.changesTime || !(this.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (this.random.nextInt(4) == 0) {
            if (!NightmareState.bloodMoon()) {
                this.previousWorldTime = level.getDayTime();
                level.setDayTime(NightmareRules.nextBloodMoonTime(level.getDayTime()));
            }
        } else if (!NightmareState.eclipse()) {
            this.previousWorldTime = level.getDayTime();
            level.setDayTime(BloodWitherRules.nextEclipseTime(level.getDayTime()));
        }
    }

    // ---- ending ----

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        this.spawnAtLocation(NightmareItems.BLOOD_STAR.get());
        this.spawnAtLocation(Items.WATER_BUCKET);
    }

    @Override
    public void die(DamageSource source) {
        cleanUp();
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        cleanUp();
        super.remove(reason);
    }

    private void giveBackBuilding() {
        if (this.playerTarget != null && !this.lastMayBuild) {
            this.lastMayBuild = true;
            this.playerTarget.getAbilities().mayBuild = true;
            if (this.playerTarget instanceof ServerPlayer sp && sp.connection != null) {
                sp.onUpdateAbilities();
            }
        }
    }

    private void cleanUp() {
        ACTIVE.remove(this);
        giveBackBuilding();
        for (Entity e : this.tracked) {
            e.discard();
        }
        this.tracked.clear();
        for (Entity e : this.crystalHeads) {
            e.discard();
        }
        this.crystalHeads.clear();
    }

    // ---- saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.origin != null) {
            tag.putIntArray("BwOrigin", this.origin);
        }
        tag.putInt("BwPhase", phase());
        tag.putInt("BwRevive", this.reviveTimer);
        tag.putInt("BwInterval", this.baseAttackInterval);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int[] o = tag.getIntArray("BwOrigin");
        if (o.length == 3) {
            this.origin = o;
        }
        setPhase(tag.getInt("BwPhase"));
        this.reviveTimer = tag.getInt("BwRevive");
        if (tag.contains("BwInterval")) {
            this.baseAttackInterval = tag.getInt("BwInterval");
        }
    }

    @Override
    public boolean hasLineOfSight(Entity entity) {
        return super.hasLineOfSight(entity);
    }

    /** Spawns are only allowed while Nightmare Mode is on, by command or ritual. */
    public static boolean allowed() {
        return NightmareState.enabled();
    }
}
