package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode Mush Worm (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): a silverfish that comes out of a
 * red mushroom cap block 1 time in 8 when a player breaks it. 12 health, speed 0.4, damage 2, no experience, drops red mushrooms,
 * and leaves a small pollen cloud where it dies. On its own it only spawns in the Underworld's flower fields.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public class MushWorm extends Silverfish {
    public MushWorm(EntityType<? extends Silverfish> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Silverfish.createAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                // Nightmare Mode sets 0.4 on a 1.6.4 silverfish, whose own speed is 0.6; scaled to today's 0.25
                .add(Attributes.MOVEMENT_SPEED, 0.25 * 0.4 / 0.6)
                .add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead) {
            level().addFreshEntity(io.github.neworangecatfish.btcf.underworld.mob.PollenCloud.at(level(), getX(), getY() + 0.6, getZ(),
                    2.0F + random.nextFloat()));
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        int n = looting + random.nextInt(2);
        if (n > 0) {
            spawnAtLocation(new ItemStack(Items.RED_MUSHROOM, n));
        }
    }

    @SubscribeEvent
    public static void capBroken(BlockEvent.BreakEvent e) {
        if (!NightmareState.enabled() || !(e.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || !e.getState().is(Blocks.RED_MUSHROOM_BLOCK) || e.getPlayer().isCreative() || level.random.nextInt(8) != 0) {
            return;
        }
        spawnAt(level, e.getPos(), e.getPlayer());
    }

    public static MushWorm spawnAt(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, Player target) {
        MushWorm worm = BtcfMobs.MUSH_WORM.get().create(level);
        if (worm == null) {
            return null;
        }
        worm.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        if (target != null) {
            worm.setTarget(target);
        }
        level.addFreshEntity(worm);
        return worm;
    }
}
