package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's two special arrows. (read) Rotten arrow: leaves the bow at 0.55 of the pull speed, cannot be picked up, vanishes in a
 * puff when it lands, and a composite bow just breaks it. Broadhead arrow: 1.5 x damage, composite bow only.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArrowItems {
    private ArrowItems() {}

    public static final String ROTTEN_TAG = "btcf_rotten";
    public static final String BROADHEAD_TAG = "btcf_broadhead";
    private static final String SLOWED_TAG = "btcf_rotten_slowed";
    public static final float ROTTEN_SPEED = 0.55F;
    public static final float BROADHEAD_DAMAGE = 1.5F;

    public static class Rotten extends ArrowItem {
        public Rotten(Properties p) {
            super(p);
        }

        @Override
        public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
            Arrow arrow = new Arrow(level, shooter);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.addTag(ROTTEN_TAG);
            return arrow;
        }
    }

    public static class Broadhead extends ArrowItem {
        public Broadhead(Properties p) {
            super(p);
        }

        @Override
        public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
            Arrow arrow = new Arrow(level, shooter);
            arrow.setBaseDamage(arrow.getBaseDamage() * BROADHEAD_DAMAGE);
            arrow.addTag(BROADHEAD_TAG);
            return arrow;
        }
    }

    private static void puff(ServerLevel level, double x, double y, double z) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH)), x, y, z, 16, 0.2, 0.2, 0.2, 0.05);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Arrow arrow) || !arrow.getTags().contains(ROTTEN_TAG)) return;
        if (arrow.getTags().contains(SLOWED_TAG)) return;
        arrow.addTag(SLOWED_TAG);
        if (arrow.getOwner() instanceof LivingEntity owner && owner.getUseItem().getItem() instanceof CompositeBowItem) {
            e.setCanceled(true);
            e.getLevel().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
            if (e.getLevel() instanceof ServerLevel sl) puff(sl, owner.getX(), owner.getEyeY(), owner.getZ());
            return;
        }
        arrow.setDeltaMovement(arrow.getDeltaMovement().scale(ROTTEN_SPEED));
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof Arrow arrow) || !arrow.getTags().contains(ROTTEN_TAG)) return;
        if (e.getRayTraceResult().getType() != HitResult.Type.BLOCK || arrow.level().isClientSide) return;
        if (arrow.level() instanceof ServerLevel sl) puff(sl, arrow.getX(), arrow.getY(), arrow.getZ());
        arrow.discard();
        e.setCanceled(true);
    }

    /** Spec items of kind "arrow" use this for the two special arrows (see {@link ToolRegistry}). */
    public static boolean isSpecial(Item item) {
        return item instanceof Rotten || item instanceof Broadhead;
    }
}
