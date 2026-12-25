package io.github.neworangecatfish.btcf.groth;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW NetherGrothSporesItem: plants a Groth (height 0) next to the clicked face, only in a Nether biome. Planting angers every
 * zombified piglin within 32 blocks at the player and fires `anger_pigmen_with_plants`. (read) NetherGrothSporesItem.
 */
public class GrothSporesItem extends Item {
    public GrothSporesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos clicked = ctx.getClickedPos();
        if (!level.getBiome(clicked).is(BiomeTags.IS_NETHER)) return InteractionResult.PASS;
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        if (!place.canPlace()) return InteractionResult.FAIL;
        BlockPos target = place.getClickedPos();
        BlockState groth = BtcfBlocks.get("nether_groth").defaultBlockState();
        if (!groth.canSurvive(level, target)) return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        level.setBlockAndUpdate(target, groth);
        level.playSound(null, target, SoundEvents.NETHER_WART_PLANTED, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (player != null) {
            angerPigmen((ServerLevel) level, player);
            if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    public static void angerPigmen(ServerLevel level, Player player) {
        for (ZombifiedPiglin pig : level.getEntitiesOfClass(ZombifiedPiglin.class, player.getBoundingBox().inflate(GrothRules.PIGMAN_ANGER_RANGE))) {
            pig.setTarget(player);
            pig.setPersistentAngerTarget(player.getUUID());
            pig.startPersistentAngerTimer();
        }
        if (player instanceof ServerPlayer sp) BtcfAdvancementApi.fire(sp, "anger_pigmen_with_plants");
    }
}
