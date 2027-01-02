package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.tinkers.TinkersCompat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;

/**
 * BTW OreBlockStaged.convertBlock: a pickaxe or a chisel that can harvest an ore does not break it; the ore turns into the
 * rough stone of its strata and the ore's items are thrown out toward the player. A chisel gives piles (iron, gold, coal dust)
 * when the difficulty says so (ShouldOresDropPilesWhenChiseled); a pickaxe gives the normal drops. Read from the CE sources
 * (OreBlockStaged, the ore classes); where the patched vanilla code calls it from is not in the sources, so triggering it
 * from the block break and costing the tool one use are inferred. Natural stone itself is handled by
 * {@link NaturalStone}, the later chipping by {@link RoughStoneBlock}.
 */
public final class OreConversion {
    private OreConversion() {}

    /** BTW getRequiredToolLevelForOre per ore: coal 0, iron and lapis 1, gold, diamond, emerald and redstone 2. */
    private static int requiredLevel(String ore) {
        return switch (ore) {
            case "coal" -> 0;
            case "iron", "lapis" -> 1;
            case "gold", "diamond", "emerald", "redstone" -> 2;
            default -> -1;
        };
    }

    /** "iron" for iron_ore, deepslate_iron_ore and btcf:deep_strata_iron_ore; null for anything else. */
    public static String oreOf(BlockState s) {
        String path = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (!path.endsWith("_ore")) return null;
        String ore = path.substring(0, path.length() - 4);
        if (ore.startsWith("deepslate_")) ore = ore.substring(10);
        else if (ore.startsWith("deep_strata_")) ore = ore.substring(12);
        return requiredLevel(ore) >= 0 ? ore : null;
    }

    /** The block an ore turns into: rough stone of its strata. */
    public static BlockState roughStoneFor(BlockState ore) {
        String path = BuiltInRegistries.BLOCK.getKey(ore.getBlock()).getPath();
        return NaturalStone.roughStone(path.startsWith("deep_strata_") ? 2 : path.startsWith("deepslate_") ? 1 : 0);
    }

    /** BTW tool level (0 wood, 1 stone, 2 iron, 3 diamond) of a pickaxe or chisel, -1 for anything else. */
    public static int toolLevel(ItemStack tool) {
        if (tool.getItem() instanceof ChiselItem c) return c.harvestLevel();
        return ToolKinds.isPickaxe(tool) ? ToolKinds.level(tool) : -1;
    }

    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Player player = e.getPlayer();
        if (player.getAbilities().instabuild) return;
        String ore = oreOf(e.getState());
        if (ore == null) return;
        ItemStack tool = player.getMainHandItem();
        int lvl = toolLevel(tool);
        // with the pickaxe ladder on, the tool's rung decides, not BTW's 0 to 3
        boolean able = LadderRules.active() ? lvl >= 0 && LadderRules.canTake(tool, e.getState()) : lvl >= requiredLevel(ore);
        if (!able || EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return;
        e.setCanceled(true);
        BlockPos pos = e.getPos();
        List<ItemStack> drops = tool.getItem() instanceof ChiselItem && dropsPiles(level)
                ? pileDrops(ore, level, e.getState(), pos, player, tool)
                : Block.getDrops(e.getState(), level, pos, null, player, tool);
        level.setBlock(pos, roughStoneFor(e.getState()), 3);
        eject(level, pos, player, drops);
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.6F + level.random.nextFloat() * 0.3F);
        tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        TinkersCompat.afterCancelledBreak(level, player, tool, e.getState(), pos);
    }

    private static boolean dropsPiles(ServerLevel level) {
        return DifficultyData.current(level.getServer()).getBool("ShouldOresDropPilesWhenChiseled");
    }

    /** What a chisel gives when piles are on: iron and gold give their pile, coal gives coal dust, the rest as a pickaxe. */
    private static List<ItemStack> pileDrops(String ore, ServerLevel level, BlockState state, BlockPos pos, Player player, ItemStack tool) {
        return switch (ore) {
            case "iron" -> List.of(new ItemStack(BtcfItems.get("iron_ore_pile")));
            case "gold" -> List.of(new ItemStack(BtcfItems.get("gold_ore_pile")));
            case "coal" -> List.of(new ItemStack(BtcfItems.get("coal_dust")));
            default -> new ArrayList<>(Block.getDrops(state, level, pos, null, player, tool));
        };
    }

    /** Throws the items out of the side of the block that faces the player (BTW ejectStackFromBlockTowardsFacing). */
    private static void eject(ServerLevel level, BlockPos pos, Player player, List<ItemStack> drops) {
        Vec3 c = Vec3.atCenterOf(pos);
        Direction side = Direction.getNearest(player.getX() - c.x, player.getEyeY() - c.y, player.getZ() - c.z);
        Vec3 at = c.add(side.getStepX() * 0.6, side.getStepY() * 0.6, side.getStepZ() * 0.6);
        for (ItemStack s : drops) {
            if (s.isEmpty()) continue;
            ItemEntity ie = new ItemEntity(level, at.x, at.y - 0.2, at.z, s.copy());
            ie.setDeltaMovement(side.getStepX() * 0.1, side.getStepY() * 0.1 + 0.05, side.getStepZ() * 0.1);
            ie.setPickUpDelay(10);
            level.addFreshEntity(ie);
        }
    }
}
