package io.github.neworangecatfish.btcf.endgame.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.vessel.DragonXp;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client side of the beacons' pull on compasses, and of the dragon orbs that do not follow players. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, value = Dist.CLIENT)
public final class ClientCompass {
    private ClientCompass() {}

    @Nullable
    private static GlobalPos pull;

    /** Plain compasses point to the beacon that pulls, if one does; lodestone compasses keep their lodestone. */
    static void register() {
        ItemProperties.register(Items.COMPASS, new ResourceLocation("angle"), new CompassItemPropertyFunction((level, stack, entity) -> {
            if (CompassItem.isLodestoneCompass(stack)) return CompassItem.getLodestonePosition(stack.getOrCreateTag());
            if (pull != null && pull.dimension() == level.dimension()) return pull;
            return CompassItem.getSpawnPosition(level);
        }));
    }

    public static void pull(ResourceLocation dimension, @Nullable BlockPos pos) {
        pull = pos == null ? null : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), pos);
    }

    public static void dragonOrb(int entityId) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(entityId) instanceof ExperienceOrb orb) DragonXp.mark(orb);
    }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        pull = null;
    }
}
