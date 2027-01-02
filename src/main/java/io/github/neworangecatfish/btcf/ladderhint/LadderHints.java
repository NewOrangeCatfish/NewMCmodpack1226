package io.github.neworangecatfish.btcf.ladderhint;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.NaturalStone;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * "Which pickaxe do I need": the ores of the pickaxe ladder say it in their tooltip and on a too-weak hit, and a too-weak
 * pickaxe leaves them in place. The locked rock (deepslate, deep strata stone, obsidian, Underworld cobble) says it too,
 * but still breaks, so nobody is shut in a hole they cannot dig out of. Only blocks in the block tag {@code btcf:ladder_gated} take part. That tag is filled by the
 * ladder's data pack, which loads with Tinkers' Construct, so without Tinkers nothing here happens.
 *
 * The pickaxe named is the lowest rung whose tool tier really gets the block's drops, asked of Forge's tier list, so the
 * message cannot disagree with what the tool does.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class LadderHints {
    /** Ores (and other blocks) the ladder locks behind a pickaxe. */
    public static final TagKey<Block> LADDER_GATED =
            TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "ladder_gated"));

    /** Tool tier of each rung, rung 1 first: flint or stone, copper, bronze, ... soulforged steel. */
    private static final String[] RUNG_TIERS = {
            "minecraft:stone", "btcf:ladder_copper", "btcf:ladder_bronze", "minecraft:iron", "btcf:ladder_deep_iron",
            "minecraft:diamond", "btcf:ladder_cobalt", "btcf:ladder_mithril", "btcf:ladder_manyullyn",
            "minecraft:netherite", "btcf:ladder_adamantium", "btcf:soulforged_steel"};

    private LadderHints() {}

    /** The lowest rung (1 to 12) that gets the block's drops, or 0 when the block is not in {@code gate}. */
    public static int rungFor(BlockState state, TagKey<Block> gate) {
        return state.is(gate) ? lowestRung(state) : 0;
    }

    /** The lowest rung whose tool tier gets the block's drops, or 0 when none does. */
    static int lowestRung(BlockState state) {
        for (int i = 0; i < RUNG_TIERS.length; i++) {
            Tier tier = TierSortingRegistry.byName(new ResourceLocation(RUNG_TIERS[i]));
            if (tier != null && TierSortingRegistry.isCorrectTierForDrops(tier, state)) {
                return i + 1;
            }
        }
        return 0;
    }

    /** "Needs a bronze pickaxe" and so on. */
    public static Component message(int rung) {
        return Component.translatable("tooltip.btcf.ladder." + rung);
    }

    /** The rung to tell this player about, or 0: a pickaxe or a bare hand on a gated block it cannot get. */
    static int hintFor(Player player, BlockState state, TagKey<Block> gate) {
        if (player.getAbilities().instabuild) {
            return 0;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && !ToolKinds.isPickaxe(held)) {
            return 0; // chisels and other tools keep their own rules
        }
        int rung = rungFor(state, gate);
        return rung == 0 || ForgeHooks.isCorrectToolForDrops(state, player) ? 0 : rung;
    }

    /** Rock the ladder names but never keeps: someone standing in a hole of it has to be able to dig out. */
    private static boolean isRock(BlockState state) {
        return NaturalStone.strataOf(state) >= 0 || state.is(Blocks.OBSIDIAN) || state.is(UnderworldBlocks.UNDERCOBBLE.get());
    }

    /**
     * A finished dig. With a too-weak pickaxe an ore stays and the player is told why; returns true then. A bare hand is
     * left alone (the ore breaks and gives nothing, as before), and so is rock.
     */
    public static boolean keepsBlock(Player player, BlockState state, TagKey<Block> gate) {
        int rung = hintFor(player, state, gate);
        if (rung == 0 || !ToolKinds.isPickaxe(player.getMainHandItem()) || isRock(state)) {
            return false;
        }
        player.displayClientMessage(message(rung), true);
        return true;
    }

    /** Before the block conversion rules (NaturalStone, OreConversion), which only see events nothing cancelled. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (keepsBlock(e.getPlayer(), e.getState(), LADDER_GATED)) {
            e.setCanceled(true);
        }
    }

    /** The first swing already says it, so nobody digs for half a minute to find out. */
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        int rung = hintFor(player, e.getLevel().getBlockState(e.getPos()), LADDER_GATED);
        if (rung > 0) {
            player.displayClientMessage(message(rung), true);
        }
    }
}
