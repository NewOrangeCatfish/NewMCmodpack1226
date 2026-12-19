package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Nightmare Mode Crimson Bottle (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): drink it to bring the Blood Moon.
 * In multiplayer every online player has to drink one within 15 seconds of each other. During a Blood Moon it skips to the next
 * morning instead. Drinking it sets the overworld clock, so the bottle works even in the Nether.
 */
public class CrimsonBottleItem extends Item {
    private static final Map<UUID, Long> DRINKERS = new HashMap<>();

    public CrimsonBottleItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player && level.getServer() != null) {
            drink(level.getServer(), player.getUUID(), level.getGameTime());
        }
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return stack;
    }

    /** Records a drinker; sets the clock when every online player drank within the window. Returns true if the clock moved. */
    public static boolean drink(MinecraftServer server, UUID drinker, long gameTime) {
        Set<UUID> online = server.getPlayerList().getPlayers().stream().map(ServerPlayer::getUUID).collect(Collectors.toSet());
        DRINKERS.keySet().retainAll(online);
        DRINKERS.entrySet().removeIf(e -> gameTime - e.getValue() > NightmareRules.BOTTLE_WINDOW_TICKS);
        DRINKERS.put(drinker, gameTime);
        if (!DRINKERS.keySet().containsAll(online)) {
            return false;
        }
        DRINKERS.clear();
        ServerLevel overworld = server.overworld();
        long time = overworld.getDayTime();
        overworld.setDayTime(NightmareRules.crimsonBottleTime(time, NightmareState.bloodMoon()));
        return true;
    }
}
