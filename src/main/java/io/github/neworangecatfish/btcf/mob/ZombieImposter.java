package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.FauxRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Zombie Imposter (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): what an angry Faux
 * Villager turns into. A fast zombie with an iron axe that does not burn, ignores fire, never breaks barricades, and hunts the
 * nearest player within 20 blocks. Health 20 plus 5 and attack 3 plus 3 per world stage. Never spawns by itself.
 */
public class ZombieImposter extends Zombie {
    public ZombieImposter(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.32D).add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public void tick() {
        if (!level().isClientSide && getTarget() == null && tickCount % 10 == 0) {
            Player nearest = level().getNearestPlayer(this, 20.0);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                setTarget(nearest);
            }
        }
        super.tick();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit) {
            if (random.nextInt(FauxRules.tannedLeatherOdds(looting)) == 0) {
                spawnAtLocation(new ItemStack(BtcfItems.get("tanned_leather")));
            } else if (random.nextInt(FauxRules.cutLeatherOdds(looting)) == 0) {
                spawnAtLocation(new ItemStack(BtcfItems.get("cut_tanned_leather")));
            }
        }
    }

    /** Stats by world stage, set once when the Imposter is created from a Faux Villager. */
    public void applyStage(int progress) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(FauxRules.imposterHealth(progress));
        }
        net.minecraft.world.entity.ai.attributes.AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(FauxRules.imposterDamage(progress));
        }
        setHealth(getMaxHealth());
    }

    /** Stage of the world for the numbers above (0 when Nightmare Mode is off). */
    public static int stage() {
        return NightmareState.enabled() ? NightmareState.stage().progress() : 0;
    }
}
