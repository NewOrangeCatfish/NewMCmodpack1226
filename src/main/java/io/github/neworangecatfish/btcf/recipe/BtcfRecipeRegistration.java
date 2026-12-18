package io.github.neworangecatfish.btcf.recipe;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the recipe types and serializers. Subscribes by annotation, so no other class needs a line for it. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BtcfRecipeRegistration {
    private BtcfRecipeRegistration() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.RECIPE_TYPE, helper -> BtcfRecipeTypes.all().forEach(helper::register));
        event.register(Registries.RECIPE_SERIALIZER, helper -> BtcfRecipeSerializers.all().forEach(helper::register));
    }
}
