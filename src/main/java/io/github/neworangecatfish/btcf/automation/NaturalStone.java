package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.difficulty.WorldRules;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.registry.BtcfRegistries;
import io.github.neworangecatfish.btcf.tinkers.TinkersCompat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * BTW's natural stone (the patched vanilla StoneBlock of BTW CE 3.1.1, CC BY 4.0, convertBlock): a pickaxe or chisel does
 * not take it out in one go. A pickaxe leaves rough stone and throws three stone pieces and a gravel pile (the classic
 * mode's stone pick breaks it instead). An iron chisel leaves rough stone and throws a brick piece; a weaker chisel first
 * cracks it, and the next hit leaves rough stone. Stone, deepslate and the deep strata stone are the three layers; the
 * pickaxe or chisel needs BTW level 0, 2 and 3 for them. Silk touch, a weaker tool and bare hands break it as before
 * (inferred: what BTW does with a tool below the layer's level is not in its sources).
 * Rough stone mined with a chisel or an iron pickaxe is chipped a step at a time instead of broken (RoughStoneBlock).
 */
public final class NaturalStone {
    private NaturalStone() {}

    public static final RegistryObject<Block> MID_ROUGH_STONE = BtcfRegistries.BLOCKS.register("mid_strata_rough_stone",
            () -> new RoughStoneBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE).strength(3.0F, 7.8F)));
    /** BTW keeps "cracked" in the stone's metadata; vanilla stone has none, so it is a block of its own. */
    public static final RegistryObject<Block> CRACKED_STONE = BtcfRegistries.BLOCKS.register("upper_strata_cracked_stone",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)));

    static void init() {
        // loads the class, so the two blocks are registered with the rest
    }

    /** 0 upper (stone), 1 mid (deepslate), 2 deep strata; -1 for anything that is not natural stone. */
    public static int strataOf(BlockState s) {
        if (s.is(Blocks.STONE) || s.is(CRACKED_STONE.get())) return 0;
        if (s.is(Blocks.DEEPSLATE)) return 1;
        return "btcf:deep_strata_stone".equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(s.getBlock()))) ? 2 : -1;
    }

    /** The BTW tool level a pickaxe or chisel needs to work a layer. */
    public static int efficientLevel(int strata) {
        return strata == 0 ? 0 : strata + 1;
    }

    public static String pieceName(int strata) {
        return strata == 2 ? "deep_strata_stone_piece" : strata == 1 ? "deepslate_piece" : "stone_piece";
    }

    public static String brickPieceName(int strata) {
        return strata == 2 ? "deep_strata_stone_brick_piece" : strata == 1 ? "deepslate_brick_piece" : "stone_brick_piece";
    }

    private static String looseName(int strata) {
        return strata == 2 ? "loose_deep_strata_cobblestone" : strata == 1 ? "loose_cobbled_deepslate" : "loose_cobblestone";
    }

    public static BlockState roughStone(int strata) {
        Block b = strata == 1 ? MID_ROUGH_STONE.get()
                : BtcfBlocks.get(strata == 2 ? "deep_strata_rough_stone" : "upper_strata_rough_stone");
        return b.defaultBlockState();
    }

    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Player player = e.getPlayer();
        if (player.getAbilities().instabuild) return;
        BlockState state = e.getState();
        ItemStack tool = player.getMainHandItem();
        int toolLevel = OreConversion.toolLevel(tool);
        if (toolLevel < 0 || EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return;
        boolean chisel = tool.getItem() instanceof ChiselItem;
        BlockPos pos = e.getPos();
        Direction side = facing(pos, player);
        if (state.getBlock() instanceof RoughStoneBlock rough) {
            if (!reaches(tool, toolLevel, rough.strata()) || rough.strata() == 0 && !chisel && toolLevel < 2) return;
            if (state.getValue(RoughStoneBlock.DAMAGE) >= 15) {
                eject(level, pos, side, new ItemStack(BtcfItems.get("gravel_pile")));
                return; // the block is used up: the break goes on and gives its own last pile
            }
            e.setCanceled(true);
            if (!chisel && LadderRules.active()) rough.finish(level, pos, state, side); // 3 hits a block, same stone out
            else rough.chip(level, pos, state, side, toolLevel);
            worked(level, pos, player, tool);
            TinkersCompat.afterCancelledBreak(level, player, tool, state, pos);
            return;
        }
        int strata = strataOf(state);
        if (strata < 0 || !reaches(tool, toolLevel, strata)) return;
        e.setCanceled(true);
        WorldRules.startle(player, pos);
        ItemStack gravel = new ItemStack(BtcfItems.get("gravel_pile"));
        if (state.is(CRACKED_STONE.get())) {
            level.setBlock(pos, roughStone(strata), 3);
            eject(level, pos, side, new ItemStack(BtcfItems.get(pieceName(strata))));
        } else if (!chisel && DifficultyData.current(level.getServer()).getBool("DoesStonePickBreakStone")) {
            level.levelEvent(2001, pos, Block.getId(state));
            level.removeBlock(pos, false);
            for (String item : new String[] {looseName(strata), pieceName(strata), "gravel_pile"}) {
                Block.popResource(level, pos, new ItemStack(BtcfItems.get(item)));
            }
        } else if (!chisel) {
            level.setBlock(pos, roughStone(strata).setValue(RoughStoneBlock.DAMAGE, 4), 3);
            eject(level, pos, side, new ItemStack(BtcfItems.get(pieceName(strata)), 3));
            eject(level, pos, side, gravel);
        } else if (toolLevel >= 2) {
            level.setBlock(pos, roughStone(strata).setValue(RoughStoneBlock.DAMAGE, 2), 3);
            eject(level, pos, side, new ItemStack(BtcfItems.get(brickPieceName(strata))));
            eject(level, pos, side, gravel);
        } else {
            level.setBlock(pos, CRACKED_STONE.get().defaultBlockState(), 3);
            eject(level, pos, side, gravel);
        }
        worked(level, pos, player, tool);
        TinkersCompat.afterCancelledBreak(level, player, tool, state, pos);
    }

    /** Whether a hammer's area takes this block of natural stone: BTW stone asks for an iron tool, a bronze one still digs it. */
    public static boolean takes(ItemStack tool, BlockState state) {
        int strata = strataOf(state);
        return strata >= 0 && reaches(tool, OreConversion.toolLevel(tool), strata);
    }

    /**
     * Whether a pickaxe or chisel works a layer. With the pickaxe ladder on, a pickaxe goes by its rung (deepslate asks
     * for bronze, the deep strata stone for deep iron); a chisel, and everything without the ladder, keeps BTW's levels.
     */
    private static boolean reaches(ItemStack tool, int toolLevel, int strata) {
        if (strata == 0 || tool.getItem() instanceof ChiselItem || !LadderRules.active()) return toolLevel >= efficientLevel(strata);
        Block layer = strata == 1 ? Blocks.DEEPSLATE : BtcfBlocks.get("deep_strata_stone");
        return tool.isCorrectToolForDrops(layer.defaultBlockState());
    }

    private static void worked(ServerLevel level, BlockPos pos, Player player, ItemStack tool) {
        level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F + level.random.nextFloat() * 0.3F);
        // The harvest listener already charged most of a block's 0.025; vanilla's own 0.005 never comes for a cancelled break.
        player.causeFoodExhaustion(0.005F);
        tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
    }

    private static Direction facing(BlockPos pos, Player player) {
        Vec3 c = Vec3.atCenterOf(pos);
        return Direction.getNearest(player.getX() - c.x, player.getEyeY() - c.y, player.getZ() - c.z);
    }

    private static void eject(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        RoughStoneBlock.eject(level, pos, side, List.of(stack));
    }
}
