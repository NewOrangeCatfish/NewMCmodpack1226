package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfTiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** The soulforged steel tools. They block like a sword; the pickaxe and the mattock also mine soulforged steel blocks. */
public final class SteelTools {
    private SteelTools() {}

    private static Block steelBlock;

    static boolean isSoulforgedSteel(BlockState state) {
        if (steelBlock == null) steelBlock = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", "soulforged_steel_block"));
        return steelBlock != null && state.is(steelBlock);
    }

    public static class Pickaxe extends PickaxeItem implements BlockingTool {
        public Pickaxe(Properties p, int damageMod, float speedMod) {
            super(BtcfTiers.SOULFORGED_STEEL, damageMod, speedMod, p);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return isSoulforgedSteel(state) ? getTier().getSpeed() : super.getDestroySpeed(stack, state);
        }

        @Override
        public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return isSoulforgedSteel(state) || super.isCorrectToolForDrops(stack, state);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return ToolBlocking.ANIM;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return ToolBlocking.USE_TIME;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ToolBlocking.use(player, hand);
        }
    }

    public static class Axe extends AxeItem implements BlockingTool {
        public Axe(Properties p, float damageMod, float speedMod) {
            super(BtcfTiers.SOULFORGED_STEEL, damageMod, speedMod, p);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return ToolBlocking.ANIM;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return ToolBlocking.USE_TIME;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ToolBlocking.use(player, hand);
        }
    }

    public static class Shovel extends ShovelItem implements BlockingTool {
        public Shovel(Properties p, float damageMod, float speedMod) {
            super(BtcfTiers.SOULFORGED_STEEL, damageMod, speedMod, p);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return ToolBlocking.ANIM;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return ToolBlocking.USE_TIME;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ToolBlocking.use(player, hand);
        }
    }

    public static class Hoe extends HoeItem implements BlockingTool {
        public Hoe(Properties p, int damageMod, float speedMod) {
            super(BtcfTiers.SOULFORGED_STEEL, damageMod, speedMod, p);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return ToolBlocking.ANIM;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return ToolBlocking.USE_TIME;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ToolBlocking.use(player, hand);
        }
    }

    public static class Sword extends SwordItem implements BlockingTool {
        public Sword(Properties p, int damageMod, float speedMod) {
            super(BtcfTiers.SOULFORGED_STEEL, damageMod, speedMod, p);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return ToolBlocking.ANIM;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return ToolBlocking.USE_TIME;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ToolBlocking.use(player, hand);
        }
    }
}
