package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Obsidian Creeper (numbers from Nightmare Mode, MIT): slow (0.18), 50 tick fuse, blast 1.5 times the stage
 * radius, only hurt by pickaxes and magic (other held items lose 3 durability), spawns below y 24 or in the Nether, drops
 * 1 to 2 obsidian. The obsidian shard item does not exist yet.
 */
public class ObsidianCreeper extends NightmareCreeper {
    public ObsidianCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, OBSIDIAN_FUSE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes().add(Attributes.MOVEMENT_SPEED, NightmareRules.OBSIDIAN_CREEPER_SPEED);
    }

    @Override
    protected float blastMultiplier() {
        return (float) NightmareRules.OBSIDIAN_BLAST_FACTOR;
    }

    @Override
    public void applyNightmareStats(int p, boolean bloodMoon) {
        NightmareMobs.setBase(this, Attributes.MAX_HEALTH, NightmareRules.obsidianCreeperHealth(p, bloodMoon));
        NightmareMobs.setBase(this, Attributes.ARMOR, NightmareRules.obsidianCreeperArmor(p));
        setHealth(getMaxHealth());
    }

    /** Only pickaxes and magic hurt it; fire, lava, falling and drowning never; anything that bypasses invulnerability still does. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.LAVA) || source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.DROWN)) {
            return false;
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            ItemStack held = attacker.getMainHandItem();
            if (held.isEmpty()) {
                return false;
            }
            if (held.getItem() instanceof PickaxeItem) {
                return super.hurt(source, amount);
            }
            if (!level().isClientSide) {
                held.hurtAndBreak(3, attacker, a -> a.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            }
            return false;
        }
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(Items.OBSIDIAN, random.nextInt(2) + 1));
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.enabled() && (pos.getY() < 24 || level.getLevel().dimension() == Level.NETHER)
                && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }
}
