package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.mixin.EyeOfEnderAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Nightmare Mode's Alchemy Powder and Ancient Sand (ItemStructureLocator, MIT): thrown, the dust flies towards the
 * nearest witch hut or desert temple. With none in range, or outside the overworld, it only puffs. Either way one is
 * used up and the next throw waits 120 ticks.
 */
public class LocatorItem extends Item {
    public static final int COOLDOWN = 120;
    /** The source searches 196 chunks; the game counts this search in placement regions of 32 chunks (inferred). */
    static final int SEARCH_REGIONS = 7;

    private final ResourceKey<Structure> structure;
    private final String event;

    public LocatorItem(ResourceKey<Structure> structure, String event, Item.Properties props) {
        super(props);
        this.structure = structure;
        this.event = event;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            throwDust(server, player, stack, find(server, player.blockPosition()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private BlockPos find(ServerLevel level, BlockPos from) {
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(structure).orElse(null);
        if (holder == null) {
            return null;
        }
        var found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holder), from, SEARCH_REGIONS, false);
        return found == null ? null : found.getFirst();
    }

    /** One throw with the target already found (or null). Public for the GameTests. */
    public void throwDust(ServerLevel level, Player player, ItemStack stack, BlockPos target) {
        if (target != null) {
            EyeOfEnder dust = new EyeOfEnder(level, player.getX(), player.getY(0.5), player.getZ());
            dust.setItem(stack);
            dust.signalTo(target);
            ((EyeOfEnderAccessor) dust).btcf$setSurviveAfterDeath(false);
            level.addFreshEntity(dust);
        } else {
            level.sendParticles(ParticleTypes.POOF, player.getX(), player.getEyeY(), player.getZ(), 12, 0.2, 0.2, 0.2, 0.02);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F, 1.0F);
        // Nightmare Mode cuts these waits to a sixth (NMInitializer.miscInit)
        player.getCooldowns().addCooldown(this, io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? COOLDOWN / 6 : COOLDOWN);
        if (player instanceof ServerPlayer sp) {
            BtcfAdvancementApi.fire(sp, event);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }
}
