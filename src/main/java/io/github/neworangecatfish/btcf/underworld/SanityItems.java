package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** What is eaten or drunk for the sake of the mind: two restoratives and the two hearts that widen it. */
public final class SanityItems {
    private SanityItems() {
    }

    /** Ticks before another restorative can be taken. */
    public static final int COOLDOWN = 600;

    private static FoodProperties bite(int nutrition) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationMod(0.0F).alwaysEat().build();
    }

    /** Lucid fruit and the clarity draught give back a share of the whole. */
    public static class Restorative extends Item {
        private final double share;
        private final UseAnim animation;

        public Restorative(double share, UseAnim animation) {
            super(new Item.Properties().stacksTo(4).food(bite(1)));
            this.share = share;
            this.animation = animation;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return animation;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide && !UnderworldSanity.ready(player)) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            if (!level.isClientSide && eater instanceof Player player && UnderworldSanity.ready(player)) {
                UnderworldSanity.restore(player, UnderworldSanity.capacity(player) * share);
                UnderworldSanity.startCooldown(player);
            }
            return super.finishUsingItem(stack, level, eater);
        }
    }

    /** A heart adds 500 to what the mind can hold, once, and only in its turn: the verdant before the mycelial. */
    public static class Heart extends Item {
        private final int level;

        public Heart(int level) {
            super(new Item.Properties().stacksTo(1).food(bite(0)));
            this.level = level;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
            if (!world.isClientSide && UnderworldSanity.level(player) != level) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return super.use(world, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity eater) {
            if (eater instanceof Player player && !world.isClientSide) {
                if (UnderworldSanity.level(player) != level) {
                    return stack;
                }
                UnderworldSanity.setLevel(player, level + 1);
                UnderworldSanity.restore(player, UnderworldSanity.PER_LEVEL);
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    BtcfAdvancementApi.fire(sp, level == 0 ? "nm_verdant_heart" : "nm_mycelial_heart");
                }
                world.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F + level * 0.2F);
            }
            return super.finishUsingItem(stack, world, eater);
        }
    }
}
