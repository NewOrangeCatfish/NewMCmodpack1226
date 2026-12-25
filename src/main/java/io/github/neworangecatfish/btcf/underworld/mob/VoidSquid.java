package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.mob.squid.SquidState;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareSquids;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NiteMode;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Void Squid (Nightmare Mode, elmi2305, MIT; new code): a squid that swims through the air of the Shadow Realm. It hunts only
 * players, snatches them with its tentacle and climbs on their heads. The hunting, tentacle and head riding are the ones this
 * mod's squids already have ({@link SquidEvents}); what differs is here.
 */
public class VoidSquid extends Squid {
    /** It forgets a player further off than this. */
    public static final double LOSE_RANGE = 16.0;
    private static final double LIFT = 100.0;

    public VoidSquid(EntityType<? extends Squid> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Drift());
    }

    /** Aimless swimming: a new heading now and then. */
    private class Drift extends Goal {
        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (random.nextInt(50) == 0 || !hasMovementVector()) {
                float heading = random.nextFloat() * Mth.TWO_PI;
                setMovementVector(Mth.cos(heading) * 0.2F, (random.nextFloat() - 0.5F) * 0.2F, Mth.sin(heading) * 0.2F);
            }
        }
    }

    /** Stage health, set once when a new one joins the world. */
    public void applyStats() {
        int stage = NightmareState.enabled() ? NightmareState.stage().progress() : 0;
        double health = (stage > 0 ? 20.0 * (stage + 1) : 25.0) * NightmareSquids.bonus() * NiteMode.mobMultiplier(this);
        NightmareMobs.setBase(this, Attributes.MAX_HEALTH, health);
        setHealth(getMaxHealth());
        if (NightmareState.enabled() && NightmareState.eclipse()) {
            getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
        }
    }

    public int tentacleCooldown() {
        return 60 - (NightmareState.enabled() ? NightmareState.stage().progress() : 0) * 10;
    }

    /** How far it looks: less, deep down. */
    public double range() {
        if (getY() < 50) {
            return getY() < 10 ? 5.0 : 10.0;
        }
        return NightmareState.eclipse() ? 16.0 : 24.0;
    }

    public static boolean prey(LivingEntity e) {
        return e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    /** The air holds it as water would. */
    @Override
    public boolean isInWater() {
        return true;
    }

    /** The player carrying one on the head can still hit it. */
    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isPassenger() && source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && prey(attacker)) {
            SquidState state = SquidEvents.state(this);
            if (state != null) {
                state.target = attacker;
            }
        }
        return hurt;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (reason == MobSpawnType.NATURAL) {
            // the spawner only picks places near the ground; the source has them appear up to 100 blocks above it
            double y = getY();
            setPos(getX(), y + random.nextInt((int) LIFT), getZ());
            if (!level.noCollision(this)) {
                setPos(getX(), y, getZ());
            }
        }
        return result;
    }

    public static boolean checkSpawnRules(EntityType<VoidSquid> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
            RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        return reason != MobSpawnType.NATURAL
                || random.nextInt(12) == 0 && level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16.0, false) == null;
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.SQUID.getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (random.nextInt(4) - looting <= 0) {
            spawnAtLocation(new ItemStack(NightmareItems.VOID_SACK.get()));
        }
        if (!recentlyHit || !NightmareState.enabled()) {
            return;
        }
        if (NightmareState.bloodMoon()) {
            int orbs = 2 + random.nextInt(4) + (looting > 0 ? random.nextInt(looting + 1) : 0);
            spawnAtLocation(new ItemStack(NightmareItems.BLOOD_ORB.get(), orbs));
        }
        if (NightmareState.eclipse()) {
            for (int i = 0; i < looting * 2 + 1; i++) {
                if (random.nextInt(12) == 0) {
                    spawnAtLocation(new ItemStack(NightmareItems.DARKSUN_FRAGMENT.get()));
                    if (random.nextBoolean()) {
                        break;
                    }
                }
            }
        }
    }
}
