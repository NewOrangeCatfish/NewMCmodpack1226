package io.github.neworangecatfish.btcf.tinkers;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The molten metals of the pickaxe ladder that Tinkers' Construct has no fluid for. They live in smelteries, melters and
 * casting only: no bucket and no block. Drawn with Tinkers' own molten textures, tinted. Registered only with Tinkers.
 */
public final class LadderFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, BtcfInfo.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, BtcfInfo.MOD_ID);

    /** metal name to its still fluid. */
    public static final Map<String, RegistryObject<Fluid>> STILL = new LinkedHashMap<>();

    static {
        molten("deep_iron", 0xFF5460A4, 800);
        molten("manganese", 0xFFA65876, 800);
        molten("mithril", 0xFF82D4DA, 1000);
        molten("ardite", 0xFFE2761E, 1000);
        molten("adamantium", 0xFF803EA8, 1000);
    }

    private LadderFluids() {}

    private static void molten(String metal, int tint, int heat) {
        String name = "molten_" + metal;
        RegistryObject<FluidType> type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                .density(2000).viscosity(10000).temperature(heat + 300).lightLevel(12)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override
                    public ResourceLocation getStillTexture() {
                        return new ResourceLocation("tconstruct", "fluid/molten/still");
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return new ResourceLocation("tconstruct", "fluid/molten/flowing");
                    }

                    @Override
                    public int getTintColor() {
                        return tint;
                    }
                });
            }
        });
        ForgeFlowingFluid.Properties[] properties = new ForgeFlowingFluid.Properties[1];
        RegistryObject<Fluid> still = FLUIDS.register(name, () -> new ForgeFlowingFluid.Source(properties[0]));
        RegistryObject<Fluid> flowing = FLUIDS.register("flowing_" + name, () -> new ForgeFlowingFluid.Flowing(properties[0]));
        properties[0] = new ForgeFlowingFluid.Properties(type, still, flowing);
        STILL.put(metal, still);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
}
