package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * BTW SpiderWebEntity: the ball of web a spider spits at a target 6 to 10 blocks away. It does no damage. Where it lands it sets
 * a cobweb (below the target's feet first, then at its feet, or the free block in front of the face it hit); where a web cannot
 * go it drops a tangled web item. Speed 1.5 and an upward kick of 0.1, as in BTW.
 */
public class SpiderWebProjectile extends ThrowableItemProjectile {
    public SpiderWebProjectile(EntityType<? extends SpiderWebProjectile> type, Level level) {
        super(type, level);
    }

    public SpiderWebProjectile(Level level, LivingEntity thrower) {
        super(BtcfMobs.SPIDER_WEB.get(), thrower, level);
    }

    /** Aims from the thrower's eyes at the target with BTW's numbers (speed 1.5, inaccuracy 1.0, +0.1 up). */
    public static SpiderWebProjectile spit(LivingEntity spider, LivingEntity target) {
        SpiderWebProjectile web = new SpiderWebProjectile(spider.level(), spider);
        web.setPos(spider.getX(), spider.getEyeY() - 0.2, spider.getZ());
        double dx = target.getX() - web.getX();
        double dy = target.getY() - web.getY();
        double dz = target.getZ() - web.getZ();
        web.shoot(dx, dy, dz, 1.5F, 1.0F);
        web.setDeltaMovement(web.getDeltaMovement().add(0, 0.1, 0));
        return web;
    }

    @Override
    protected Item getDefaultItem() {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "tangled_web"));
        return item == null || item == Items.AIR ? Items.COBWEB : item;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity e = hit.getEntity();
        e.hurt(damageSources().thrown(this, getOwner()), 0.0F);
        if (!level().isClientSide()) {
            if (nightmareWebHit(e)) {
                return;
            }
            BlockPos feet = e.blockPosition();
            if (!tryWeb(feet.below()) && !tryWeb(feet)) {
                dropTangledWeb(feet);
            }
        }
    }

    /**
     * Nightmare Mode (1.1.6 by elmi2305, MIT; new code): web slows a player it hits. A slime's web slows more and leaves no
     * web behind; returns true in that case.
     */
    public boolean nightmareWebHit(Entity target) {
        if (!io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            return false;
        }
        boolean slime = getOwner() instanceof net.minecraft.world.entity.monster.Slime;
        if (target instanceof net.minecraft.world.entity.player.Player player) {
            int amplifier = slime ? 1 : 0;
            int progress = io.github.neworangecatfish.btcf.nightmare.NightmareState.stage().progress();
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (amplifier + 1) * (20 + progress * 20), amplifier));
        }
        return slime;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!level().isClientSide()) {
            if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                    && getOwner() instanceof net.minecraft.world.entity.monster.Slime) {
                return;
            }
            BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
            if (!tryWeb(pos)) {
                dropTangledWeb(pos);
            }
        }
    }

    @Override
    protected void onHit(net.minecraft.world.phys.HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) {
            discard();
        }
    }

    /** A web goes where the block is air or can be replaced and holds no fluid. */
    public static boolean canWebReplace(BlockState state) {
        return state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty());
    }

    private boolean tryWeb(BlockPos pos) {
        if (canWebReplace(level().getBlockState(pos))) {
            level().setBlockAndUpdate(pos, Blocks.COBWEB.defaultBlockState());
            return true;
        }
        return false;
    }

    private void dropTangledWeb(BlockPos pos) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "tangled_web"));
        if (item == null || item == Items.AIR) {
            return;
        }
        double f = 0.7;
        ItemEntity drop = new ItemEntity(level(), pos.getX() + random.nextFloat() * f + (1 - f) * 0.5,
                pos.getY() + random.nextFloat() * f + (1 - f) * 0.5, pos.getZ() + random.nextFloat() * f + (1 - f) * 0.5, new ItemStack(item));
        drop.setPickUpDelay(10);
        level().addFreshEntity(drop);
    }
}
