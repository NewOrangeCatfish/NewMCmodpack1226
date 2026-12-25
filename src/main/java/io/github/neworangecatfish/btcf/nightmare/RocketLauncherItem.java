package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Nightmare Mode's Rocket Launcher (ItemRPG, MIT): each use throws lit TNT like a snowball, with a 14 tick fuse. It does
 * not fire in the No Hit challenge.
 */
public class RocketLauncherItem extends Item {
    public static final int FUSE = 14;
    /** A thrown snowball's speed. */
    private static final double SPEED = 1.5;

    public RocketLauncherItem(Item.Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (NightmareState.noHit()) {
            return InteractionResultHolder.pass(stack);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide) {
            PrimedTnt rocket = new PrimedTnt(level, player.getX(), player.getEyeY() - 0.1, player.getZ(), player);
            Vec3 aim = player.getLookAngle().scale(SPEED);
            rocket.setDeltaMovement(aim);
            rocket.setFuse(FUSE);
            level.addFreshEntity(rocket);
        }
        return InteractionResultHolder.consume(stack);
    }
}
