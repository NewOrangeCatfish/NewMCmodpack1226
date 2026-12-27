package io.github.neworangecatfish.btcf.locator;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Pile of soul sand, BTW SoulSandPileItem. In the Nether it finds the nearest fortress within 128 chunks, fires
 * locate_fortress_with_pile and sends a trail that drifts 6 blocks towards it; if a fortress lies within 128 blocks
 * the trail reports locate_fortress_bounds_with_pile to players near it when it flies inside the fortress box.
 * In the Overworld it points at the nearest hardcore spawn location (`SpawnLocations`, filled when HardcoreSpawn assigns one);
 * with none yet the trail only hovers. (read: BTW CE SoulSandPileItem and SoulSandEntity)
 */
public class SoulSandPileItem extends Item {
    public static final int COOLDOWN = 120;

    public SoulSandPileItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel sl)) return InteractionResultHolder.consume(stack);
        double px = player.getX(), py = player.getY() + 2.0, pz = player.getZ();
        double tx = px, tz = pz;
        boolean found = false;
        BoundingBox bounds = null;
        if (level.dimension() == Level.OVERWORLD) {
            // BTW: the nearest hardcore spawn location of the world (list kept by the End Game thread, filled by HardcoreSpawn)
            BlockPos spawn = io.github.neworangecatfish.btcf.endgame.pile.SpawnLocations.get(sl.getServer()).closest(px, pz);
            if (spawn != null) {
                found = true;
                tx = spawn.getX();
                tz = spawn.getZ();
            }
        }
        if (level.dimension() == Level.NETHER) {
            PileTargets targets = PileTargets.get();
            Optional<BlockPos> fortress = targets.fortress(sl, player.blockPosition());
            if (fortress.isPresent()) {
                found = true;
                tx = fortress.get().getX();
                tz = fortress.get().getZ();
                bounds = targets.fortressBounds(sl, player.blockPosition(), fortress.get()).orElse(null);
                if (player instanceof ServerPlayer sp) BtcfAdvancementApi.fire(sp, "locate_fortress_with_pile", Map.of());
            }
        }
        PileTracers.add(sl, PileFlight.soulSand(px, py, pz, tx, tz), 0, true, bounds);
        level.playSound(null, player.blockPosition(), found ? SoundEvents.SOUL_ESCAPE : SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        // Nightmare Mode cuts these waits to a sixth (NMInitializer.miscInit)
        player.getCooldowns().addCooldown(this, io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? COOLDOWN / 6 : COOLDOWN);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
