package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup of the Nightmare tools: the iron rod shows its cast texture like the game's rod does. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NightmareGearClient {
    private NightmareGearClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(NightmareItems.IRON_FISHING_ROD.get(), new ResourceLocation("cast"),
                (stack, level, entity, seed) -> {
                    if (!(entity instanceof Player p) || p.fishing == null) {
                        return 0.0F;
                    }
                    boolean main = p.getMainHandItem() == stack;
                    boolean off = p.getOffhandItem() == stack && !(p.getMainHandItem().getItem() instanceof FishingRodItem);
                    return main || off ? 1.0F : 0.0F;
                }));
    }
}
