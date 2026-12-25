package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup of the Nightmare gear: the iron rod's cast texture and the Steel Locker's screen. */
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
        event.enqueueWork(() -> {
            ItemProperties.register(NightmareItems.ECLIPSE_BOW.get(), new ResourceLocation("pulling"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            ItemProperties.register(NightmareItems.ECLIPSE_BOW.get(), new ResourceLocation("pull"),
                    (stack, level, entity, seed) -> entity == null || entity.getUseItem() != stack ? 0.0F
                            : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
        });
        event.enqueueWork(() -> MenuScreens.register(NightmareBlocks.STEEL_LOCKER_MENU.get(), SteelLockerScreen::new));
    }
}
