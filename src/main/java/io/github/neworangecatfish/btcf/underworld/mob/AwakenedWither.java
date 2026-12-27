package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.core.nightmare.FearRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import io.github.neworangecatfish.btcf.mixin.WitherBossAccessor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Awakened Wither (Nightmare Mode's unfinished Underworld, elmi2305, MIT; new code). Phase 1 it swoops and picks an attack
 * now and then, vanishing while the attack lasts; brought to the end of its health it heals in full, strips its target's good
 * effects and fights a harder phase 2 in which every player in the Underworld slowly loses maximum health (dying restores it).
 * It can only be hurt while it shows itself, 20 at most a hit. While it is gone its target cannot build or dig.
 */
public class AwakenedWither extends WitherBoss {
    public static final int AWAKENING = 0;
    public static final int FIRST = 1;
    public static final int CHANGING = 2;
    public static final int SECOND = 3;

    public static final int NONE = -1;
    public static final int SKULL_RAIN = 1;
    public static final int BARRAGE = 2;
    public static final int TELEPORT = 3;
    public static final int HORDE = 4;
    public static final int LAUNCH = 5;
    public static final int SHADOW_BARRAGE = 6;

    public static final int INTRO_TICKS = 200;
    public static final int CHANGE_TICKS = 180;
    public static final int DRAIN_TICKS = 300;
    public static final float DAMAGE_CAP = 20.0F;
    public static final String SUMMONED_TAG = "btcf_aw_summon";
    public static final String RAIN_TAG = "btcf_aw_rain";
    public static final String DRAIN_TAG = "btcf_aw_drain";
    public static final UUID DRAIN_ID = UUID.fromString("8f7f4a10-6a1f-4c55-9d0e-3b7a1f0c2a51");

    private static final Set<AwakenedWither> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(AwakenedWither.class, EntityDataSerializers.INT);
    private static final List<MobEffect> GOOD = List.of(MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE, MobEffects.DIG_SPEED,
            MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED, MobEffects.HEALTH_BOOST,
            MobEffects.ABSORPTION, MobEffects.SATURATION);

    private boolean showing;
    private int changeTimer = -1;
    private int passive = -1;
    private double hover = 5.0;
    private int attackTimer;
    private int interval = 420;
    private int attack = NONE;
    private int fireRate = -1;
    private boolean summoning;
    private int attackLength;
    private int windup = -1;
    private boolean launched;
    private final List<Entity> summoned = new ArrayList<>();
    private Player prey;
    private boolean sees;
    private int drainTimer;
    private final int[] headShots = new int[2];
    private final int[] headTimers = new int[2];
    private boolean piercing;

    public AwakenedWither(EntityType<? extends WitherBoss> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return WitherBoss.createAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ARMOR, 10.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_PHASE, AWAKENING);
    }

    public int phase() {
        return entityData.get(DATA_PHASE);
    }

    private void setPhase(int phase) {
        entityData.set(DATA_PHASE, phase);
    }

    public int attack() {
        return attack;
    }

    public boolean showing() {
        return showing;
    }

    /** The Awakened Wither after this player that has gone out of reach, if any: they may not build or dig then. */
    public static boolean holdsBack(Player player) {
        for (AwakenedWither w : ACTIVE) {
            if (w.level() == player.level() && w.isAlive() && w.prey == player && !w.showing && w.phase() != AWAKENING) {
                return true;
            }
        }
        return false;
    }

    /** Calls one up at a spot, as the soul urn ritual does: it gathers itself for ten seconds first. */
    public static AwakenedWither summon(ServerLevel level, double x, double y, double z) {
        AwakenedWither wither = UnderworldMobs.AWAKENED_WITHER.get().create(level);
        wither.moveTo(x, y, z, 0.0F, 0.0F);
        wither.beginIntro();
        level.addFreshEntity(wither);
        level.playSound(null, wither.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 4.0F, 0.8F);
        return wither;
    }

    private void beginIntro() {
        setPhase(AWAKENING);
        setInvulnerableTicks(INTRO_TICKS);
        setHealth(getMaxHealth() / 20.0F);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        beginIntro();
        return result;
    }

    // ---- what reaches it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (level().isClientSide || !showing || phase() == AWAKENING || phase() == CHANGING) {
            return false;
        }
        amount = Math.min(amount, DAMAGE_CAP);
        if (phase() == FIRST && getHealth() <= amount + 1.0F) {
            beginChange();
            return false;
        }
        // arrows still find it in its armoured phase, which the Wither itself would turn away
        piercing = true;
        try {
            return super.hurt(source, amount);
        } finally {
            piercing = false;
        }
    }

    @Override
    public boolean isPowered() {
        return !piercing && phase() == SECOND;
    }

    @Override
    public boolean isPickable() {
        return showing && getInvulnerableTicks() <= 0 && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return showing && target instanceof Player && super.canAttack(target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (showing) {
            super.performRangedAttack(target, power);
        }
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide) {
            ACTIVE.add(this);
        }
    }

    @Override
    public void onRemovedFromWorld() {
        ACTIVE.remove(this);
        super.onRemovedFromWorld();
    }

    // ---- the tick ----

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        setNoGravity(true);
        if (getInvulnerableTicks() > 0) {
            introStep(level, getInvulnerableTicks() - 1);
            return;
        }
        if (phase() == AWAKENING) {
            wake(level);
        }
        // the Wither's own side heads, block breaking and boss bar, then the source's second set of side head shots on top
        super.customServerAiStep();
        sideHeads(level);
    }

    /** One tick of the intro with {@code left} ticks to go: lightning, words and healing, then it wakes in a blast. */
    public void introStep(ServerLevel level, int left) {
        setInvulnerableTicks(left);
        if (getDeltaMovement().y < 0.22) {
            setDeltaMovement(getDeltaMovement().add(0.0, 0.025, 0.0));
        }
        if (left % 2 == 0) {
            double radius = 10 + left * 0.04;
            for (int i = 0; i < 10; i++) {
                double angle = i / 10.0 * Math.PI * 2 + (INTRO_TICKS - left) * 0.05;
                double x = getX() + Math.cos(angle) * radius;
                double z = getZ() + Math.sin(angle) * radius;
                level.sendParticles(ParticleTypes.PORTAL, x, getY() + (random.nextDouble() - 0.5) * 8, z, 0,
                        (getX() - x) * 0.04, 0.04, (getZ() - z) * 0.04, 1.0);
            }
        }
        if (left == 170) {
            lightning(level, 0, 0);
        } else if (left == 90) {
            tell(level, "awakening", ChatFormatting.DARK_PURPLE);
            lightning(level, 3, 0);
            lightning(level, -3, 0);
        } else if (left == 40) {
            lightning(level, 0, 3);
            lightning(level, 0, -3);
        } else if (left <= 0) {
            wake(level);
        }
        if (tickCount % 8 == 0) {
            heal(25.0F);
        }
        ((WitherBossAccessor) this).btcf$bossEvent().setProgress(getHealth() / getMaxHealth());
    }

    private void wake(ServerLevel level) {
        level.explode(this, getX(), getEyeY(), getZ(), 6.0F, false, Level.ExplosionInteraction.NONE);
        level.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 4.0F, 1.0F);
        setPhase(FIRST);
        showing = true;
        setInvisible(false);
    }

    private void lightning(ServerLevel level, int dx, int dz) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(getX() + dx, getY(), getZ() + dz);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    private void tell(ServerLevel level, String key, ChatFormatting colour) {
        Player to = prey != null ? prey : level.getNearestPlayer(this, 64.0);
        if (to != null) {
            to.sendSystemMessage(Component.translatable("bosses.btcf.awakened_wither." + key).withStyle(colour));
        }
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && isAlive() && getInvulnerableTicks() <= 0 && phase() != AWAKENING) {
            think((ServerLevel) level());
        }
        super.aiStep(); // slows the climb, turns the side heads and runs the ordinary mob step
    }

    private static boolean fair(Player p) {
        return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    /** The source's brain: whom it is after, which attack and when, where it floats. */
    private void think(ServerLevel level) {
        if (!fair(prey) || prey.level() != level) {
            prey = level.getNearestPlayer(getX(), getY(), getZ(), 64.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        }
        if (phase() == CHANGING) {
            change(level);
            return;
        }
        if (prey == null) {
            return;
        }
        if (tickCount % 4 == 0) {
            breakThrough(level, getBoundingBox().inflate(0.5, 0.0, 0.5));
        }
        summoned.removeIf(e -> !e.isAlive());
        if (tickCount % interval == interval - 1 && passive == -1 && summoned.isEmpty()) {
            chooseAttack();
        }
        if (attackTimer % (interval + 200) == interval + 199) {
            setAttack(attack);
            if (passive == -1) {
                passive = attackLength;
            }
            if (attack == SKULL_RAIN) {
                passivity(false);
                strike(level);
            } else {
                strike(level);
                passivity(summoning);
            }
        } else {
            attackTimer = (attackTimer + 1) % 3000;
            showing = true;
            setInvisible(false);
        }
        if (phase() == SECOND && ++drainTimer >= DRAIN_TICKS) {
            drainTimer = 0;
            for (Player p : level.players()) {
                if (fair(p)) {
                    drain(p);
                    p.sendSystemMessage(Component.translatable("bosses.btcf.awakened_wither.drain").withStyle(ChatFormatting.DARK_RED));
                }
            }
        }
        if (tickCount % 6 == 0 && prey instanceof ServerPlayer hunted) {
            BtcfNetwork.sendCue(hunted, BtcfNetwork.ClientCue.FEAR_FLOOR, FearRules.AWAKENED_WITHER, 0);
        }
        float aimed = getYRot();
        sees = hasLineOfSight(prey);
        if (!sees && showing) {
            hover = 1.0;
        }
        Vec3 v = getDeltaMovement();
        double vx = v.x;
        double vy = v.y;
        double vz = v.z;
        if (getY() < prey.getY() + hover) {
            vy = Math.max(vy, 0.0);
            vy += (0.5 - vy) * 0.6;
        }
        double dx = prey.getX() - getX();
        double dz = prey.getZ() - getZ();
        double flat = dx * dx + dz * dz;
        if (flat > 9.0 && showing) {
            double d = Math.sqrt(flat);
            double pull = sees ? 0.6 : 0.85;
            vx += (dx / d * 0.5 - vx) * pull;
            vz += (dz / d * 0.5 - vz) * pull;
        }
        setDeltaMovement(vx, vy, vz);
        setYRot(vx * vx + vz * vz > 0.05 ? (float) Math.atan2(vz, vx) * Mth.RAD_TO_DEG - 90.0F : aimed);
        if (flat > 1024.0 && !showing && summoned.isEmpty()) {
            teleportTo(prey.getX(), prey.getY() + 8.0, prey.getZ());
        }
        if (!sees && showing && tickCount % 180 == 0) {
            teleportTo(prey.getX() + (random.nextDouble() - 0.5) * 8, prey.getY() + 1.0, prey.getZ() + (random.nextDouble() - 0.5) * 8);
        }
    }

    private void chooseAttack() {
        int pool = (phase() == SECOND ? 6 : 4) + 1; // 0 is a pause
        int next = 0;
        for (int tries = 0; tries < 30; tries++) {
            next = random.nextInt(pool);
            if (next != attack && (next != LAUNCH || random.nextInt(5) == 0)) {
                break;
            }
        }
        attack = next;
        setAttack(next);
        windup = -1;
        launched = false;
    }

    /** How often an attack strikes and how long it keeps the Wither out of reach. */
    private void setAttack(int which) {
        boolean second = phase() == SECOND;
        summoning = which == HORDE;
        switch (which) {
            case SKULL_RAIN -> {
                fireRate = 2;
                attackLength = second ? 320 : 400;
            }
            case BARRAGE -> {
                fireRate = 3;
                attackLength = second ? 280 : 100;
            }
            case TELEPORT -> {
                fireRate = 6;
                attackLength = 300;
            }
            case HORDE -> {
                fireRate = -1;
                attackLength = second ? 520 : 440;
            }
            case LAUNCH -> {
                fireRate = -1;
                attackLength = 200;
            }
            case SHADOW_BARRAGE -> {
                fireRate = 8;
                attackLength = 300;
            }
            default -> {
            }
        }
    }

    private void show() {
        if (!showing) {
            attackTimer++;
        }
        passive = -1;
        showing = true;
        setInvisible(false);
        hover = phase() == SECOND ? 4.0 : 5.0;
    }

    private void hide() {
        showing = false;
        setInvisible(true);
        hover = 12.0;
        setTarget(null);
    }

    private void passivity(boolean waitingOnHorde) {
        if (passive > 0) {
            passive--;
            hide();
            if (waitingOnHorde && summoned.isEmpty()) {
                show();
            }
        } else {
            if (waitingOnHorde) {
                dismiss();
            }
            show();
        }
    }

    private void dismiss() {
        summoned.forEach(Entity::discard);
        summoned.clear();
    }

    private void strike(ServerLevel level) {
        if (prey == null || (fireRate != -1 && tickCount % fireRate != 0)) {
            return;
        }
        switch (attack) {
            case SKULL_RAIN -> skullRain(level);
            case BARRAGE -> barrage();
            case TELEPORT -> teleportStrike();
            case HORDE -> horde(level);
            case LAUNCH -> launch(level);
            case SHADOW_BARRAGE -> {
                barrage();
                if (tickCount % 40 == 0) {
                    prey.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), this);
                    prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                }
            }
            default -> {
            }
        }
    }

    private void skullRain(ServerLevel level) {
        int count = phase() == SECOND ? 4 : 3;
        for (int i = 0; i < count; i++) {
            Vec3 from = new Vec3(prey.getX() + (random.nextDouble() - 0.5) * 22.0, prey.getY() + 24 + random.nextInt(8),
                    prey.getZ() + (random.nextDouble() - 0.5) * 22.0);
            Vec3 way = new Vec3((random.nextDouble() - 0.5) * 0.5, -(0.75 + random.nextDouble() * 0.35),
                    (random.nextDouble() - 0.5) * 0.5).normalize();
            boolean blue = phase() == SECOND && random.nextInt(4) == 0;
            WitherSkull skull = skull(from, way, blue);
            skull.getPersistentData().putBoolean(RAIN_TAG, true);
            if (!blue && random.nextInt(32) == 0) {
                skull.getPersistentData().putBoolean(DRAIN_TAG, true);
            }
        }
        level.playSound(null, blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    private WitherSkull skull(Vec3 from, Vec3 way, boolean blue) {
        WitherSkull skull = new WitherSkull(level(), this, way.x, way.y, way.z);
        skull.setPos(from.x, from.y, from.z);
        skull.setDangerous(blue);
        level().addFreshEntity(skull);
        return skull;
    }

    private Vec3 head(int index) {
        if (index <= 0) {
            return new Vec3(getX(), getY() + 3.0, getZ());
        }
        float a = (yBodyRot + 180 * (index - 1)) * Mth.DEG_TO_RAD;
        return new Vec3(getX() + Mth.cos(a) * 1.3, getY() + 2.2, getZ() + Mth.sin(a) * 1.3);
    }

    private void shoot(int head, Vec3 at, boolean blue) {
        Vec3 from = head(head);
        level().playSound(null, blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 2.0F, 1.0F);
        skull(from, at.subtract(from), blue);
    }

    private Vec3 middle(Player p) {
        return p.position().add(0.0, p.getEyeHeight() * 0.5, 0.0);
    }

    private void barrage() {
        int head = random.nextInt(3);
        shoot(head, middle(prey), false);
        if (phase() == SECOND && random.nextInt(4) == 0) {
            shoot((head + 1) % 3, middle(prey), false);
        }
    }

    private void teleportStrike() {
        teleportTo(prey.getX() + (random.nextDouble() - 0.5) * 14, prey.getY() + 3 + random.nextInt(4),
                prey.getZ() + (random.nextDouble() - 0.5) * 14);
        shoot(0, middle(prey), false);
    }

    private void horde(ServerLevel level) {
        if (!summoned.isEmpty()) {
            return;
        }
        boolean second = phase() == SECOND;
        int count = second ? 5 : 3;
        for (int i = 0; i < count; i++) {
            Mob mob;
            MobEffectInstance boost;
            MobEffectInstance extra = null;
            switch (random.nextInt(second ? 5 : 3)) {
                case 2 -> {
                    mob = BtcfMobs.SHADOW_ZOMBIE.get().create(level);
                    boost = forever(MobEffects.DAMAGE_RESISTANCE, 1);
                }
                case 3 -> {
                    mob = EntityType.ENDERMAN.create(level);
                    boost = forever(MobEffects.MOVEMENT_SPEED, 2);
                }
                case 4 -> {
                    mob = EntityType.WITCH.create(level);
                    boost = forever(MobEffects.DAMAGE_RESISTANCE, 1);
                }
                default -> {
                    mob = EntityType.WITHER_SKELETON.create(level);
                    boost = forever(MobEffects.MOVEMENT_SPEED, 1);
                    extra = forever(MobEffects.DAMAGE_RESISTANCE, 0);
                }
            }
            double x = prey.getX() + (random.nextBoolean() ? 1 : -1) * (4 + random.nextInt(10));
            double z = prey.getZ() + (random.nextBoolean() ? 1 : -1) * (4 + random.nextInt(10));
            call(level, mob, x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), z, boost, extra);
        }
        if (second) {
            double x = prey.getX() + (random.nextBoolean() ? 1 : -1) * (5 + random.nextInt(5));
            double z = prey.getZ() + (random.nextBoolean() ? 1 : -1) * (5 + random.nextInt(5));
            call(level, EntityType.BLAZE.create(level), x,
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)) + random.nextInt(4) + 1, z,
                    forever(MobEffects.MOVEMENT_SPEED, 1), null);
        }
    }

    private static MobEffectInstance forever(MobEffect effect, int amplifier) {
        return new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, amplifier);
    }

    private void call(ServerLevel level, Mob mob, double x, double y, double z, MobEffectInstance boost, MobEffectInstance extra) {
        mob.moveTo(x, y, z, random.nextFloat() * 360.0F, 0.0F);
        mob.addEffect(boost);
        if (extra != null) {
            mob.addEffect(extra);
        }
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
        }
        mob.getPersistentData().putBoolean(SUMMONED_TAG, true);
        level.addFreshEntity(mob);
        mob.setTarget(prey);
        summoned.add(mob);
    }

    private void launch(ServerLevel level) {
        if (windup < 0 && !launched) {
            windup = 80;
            tell(level, "launch_warning", ChatFormatting.GOLD);
            return;
        }
        if (launched || windup <= 0) {
            return;
        }
        if (--windup % 4 == 0) {
            for (int i = 0; i < 8; i++) {
                double rx = (random.nextDouble() - 0.5) * 18;
                double rz = (random.nextDouble() - 0.5) * 18;
                level.sendParticles(ParticleTypes.PORTAL, prey.getX() + rx, prey.getY() + random.nextDouble() * 2, prey.getZ() + rz, 0,
                        -rx * 0.07, 0.06, -rz * 0.07, 1.0);
            }
        }
        if (windup <= 0) {
            launched = true;
            if (distanceToSqr(prey) < 1024.0) {
                prey.setDeltaMovement(prey.getDeltaMovement().x * 0.2, 2.4, prey.getDeltaMovement().z * 0.2);
                prey.fallDistance = 0.0F;
                prey.hurtMarked = true;
            }
        }
    }

    // ---- the side heads' second set of shots ----

    private void sideHeads(ServerLevel level) {
        for (int i = 1; i < 3; i++) {
            if (tickCount < headTimers[i - 1]) {
                continue;
            }
            headTimers[i - 1] = tickCount + 10 + random.nextInt(10);
            if (++headShots[i - 1] > 15) {
                shoot(i, new Vec3(getX() + (random.nextDouble() - 0.5) * 20, getY() + (random.nextDouble() - 0.5) * 10,
                        getZ() + (random.nextDouble() - 0.5) * 20), true);
                headShots[i - 1] = 0;
            }
            int id = getAlternativeTarget(i);
            if (id > 0) {
                Entity target = level.getEntity(id);
                if (target instanceof LivingEntity living && living.isAlive() && distanceToSqr(living) <= 900.0 && hasLineOfSight(living)) {
                    shoot(i, living.getEyePosition(), false);
                    headTimers[i - 1] = tickCount + 40 + random.nextInt(20);
                    headShots[i - 1] = 0;
                } else {
                    setAlternativeTarget(i, 0);
                }
                continue;
            }
            for (Player p : level.players()) {
                if (fair(p) && getBoundingBox().inflate(20.0, 8.0, 20.0).intersects(p.getBoundingBox()) && hasLineOfSight(p)) {
                    setAlternativeTarget(i, p.getId());
                    break;
                }
            }
        }
        setAlternativeTarget(0, 0); // the body is steered in think(), not by the Wither's own chase
    }

    // ---- the change of phase ----

    private void beginChange() {
        setPhase(CHANGING);
        changeTimer = CHANGE_TICKS;
        heal(getMaxHealth());
        dismiss();
        passive = -1;
        attack = NONE;
        hide();
        level().playSound(null, blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 4.0F, 0.6F);
        tell((ServerLevel) level(), "phase_shift", ChatFormatting.DARK_PURPLE);
    }

    private void change(ServerLevel level) {
        changeTimer--;
        if (getDeltaMovement().y < 0.28) {
            setDeltaMovement(getDeltaMovement().add(0.0, 0.036, 0.0));
        }
        if (tickCount % 3 == 0) {
            double radius = 5 + 12 * Math.sin(changeTimer / (double) CHANGE_TICKS * Math.PI);
            for (int i = 0; i < 12; i++) {
                double angle = i / 12.0 * Math.PI * 2 + changeTimer * 0.08;
                double x = getX() + Math.cos(angle) * radius;
                double z = getZ() + Math.sin(angle) * radius;
                level.sendParticles(ParticleTypes.PORTAL, x, getY() + 2 + random.nextDouble() * 3, z, 0,
                        (getX() - x) * 0.07, 0.05, (getZ() - z) * 0.07, 1.0);
            }
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2, getZ(), 1, 0.0, 0.05, 0.0, 0.0);
        }
        if (changeTimer == 140) {
            tell(level, "evolving", ChatFormatting.DARK_PURPLE);
        } else if (changeTimer == 90) {
            tell(level, "purge_warning", ChatFormatting.RED);
        } else if (changeTimer == 60) {
            if (prey != null) {
                GOOD.forEach(prey::removeEffect);
            }
            lightning(level, 0, 0);
        } else if (changeTimer <= 0) {
            setPhase(SECOND);
            changeTimer = -1;
            interval = 300;
            attackTimer = 0;
            attack = NONE;
            showing = false;
            show();
            level.explode(this, getX(), getY(), getZ(), 5.5F, false, Level.ExplosionInteraction.NONE);
            tell(level, "reborn", ChatFormatting.DARK_RED);
        }
    }

    /** One point of maximum health gone, until the player dies. */
    public static void drain(Player p) {
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        AttributeModifier old = health.getModifier(DRAIN_ID);
        double amount = (old == null ? 0.0 : old.getAmount()) - 1.0;
        health.removeModifier(DRAIN_ID);
        health.addPermanentModifier(new AttributeModifier(DRAIN_ID, "btcf awakened wither drain", amount, AttributeModifier.Operation.ADDITION));
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
    }

    /** It flies through whatever is in the way, but for what nothing breaks and the way home. */
    private void breakThrough(ServerLevel level, AABB box) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ), Mth.floor(box.maxX),
                Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || state.is(Blocks.CRYING_OBSIDIAN)
                    || state.is(UnderworldBlocks.PORTAL_CORE.get()) || state.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE)) {
                continue;
            }
            broke |= level.destroyBlock(pos, false, this);
        }
        if (broke) {
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.5, getZ(), 1, 0.5, 0.5, 0.5, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        dismiss();
        ACTIVE.remove(this);
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        ItemEntity star = spawnAtLocation(UnderworldMobs.AWAKENED_STAR.get());
        if (star != null) {
            star.setExtendedLifetime();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int phase = tag.getInt("Phase");
        // a change of phase that was cut short is over when it loads again
        setPhase(phase == CHANGING ? SECOND : phase);
        interval = phase() == SECOND ? 300 : 420;
        showing = phase() != AWAKENING;
        setInvisible(false);
    }
}
