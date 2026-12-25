package io.github.neworangecatfish.btcf.infested;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW infested block (SilverfishBlock): a stone block with a silverfish inside. Breaking it drops nothing and releases the
 * silverfish, unless the tool has silk touch or tile drops are off. The block has no host block (BTW drops nothing either).
 */
public class BtcfInfestedBlock extends Block {
    public BtcfInfestedBlock(Properties props) {
        super(props);
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) {
            releaseSilverfish(level, pos);
        }
    }

    public static void releaseSilverfish(ServerLevel level, BlockPos pos) {
        Silverfish fish = EntityType.SILVERFISH.create(level);
        if (fish != null) {
            fish.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            level.addFreshEntity(fish);
            fish.spawnAnim();
        }
    }
}
