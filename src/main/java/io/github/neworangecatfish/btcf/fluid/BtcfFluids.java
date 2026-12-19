package io.github.neworangecatfish.btcf.fluid;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Shared fluid base for the BTW fluids that flow like water: milk and chocolate milk (BTW's MilkBlock and
 * ChocolateMilkBlock are fluid blocks). Cement is not a fluid in BTW (it has its own spreading block, see
 * {@code cement.CementBlock}). Other threads that need to place milk (cow squirting, dispensers) use
 * {@link #MILK_SOURCE} and {@link #CHOCOLATE_MILK_SOURCE}; the blocks are the registry entries {@code milk_fluid} and
 * {@code chocolate_milk_fluid}, installed through {@link #installBlockHooks()}.
 */
public final class BtcfFluids {
    private BtcfFluids() {}

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, BtcfInfo.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, BtcfInfo.MOD_ID);

    public static final RegistryObject<FluidType> MILK_TYPE = TYPES.register("milk", () -> type("block/milk"));
    public static final RegistryObject<FluidType> CHOCOLATE_MILK_TYPE = TYPES.register("chocolate_milk", () -> type("block/chocolate_milk"));

    public static final RegistryObject<FlowingFluid> MILK_SOURCE = FLUIDS.register("milk", () -> new ForgeFlowingFluid.Source(milkProps()));
    public static final RegistryObject<FlowingFluid> MILK_FLOWING = FLUIDS.register("flowing_milk", () -> new ForgeFlowingFluid.Flowing(milkProps()));
    public static final RegistryObject<FlowingFluid> CHOCOLATE_MILK_SOURCE = FLUIDS.register("chocolate_milk", () -> new ForgeFlowingFluid.Source(chocolateProps()));
    public static final RegistryObject<FlowingFluid> CHOCOLATE_MILK_FLOWING = FLUIDS.register("flowing_chocolate_milk", () -> new ForgeFlowingFluid.Flowing(chocolateProps()));

    private static ForgeFlowingFluid.Properties milkProps() {
        return new ForgeFlowingFluid.Properties(MILK_TYPE, MILK_SOURCE, MILK_FLOWING)
                .block(() -> (LiquidBlock) BtcfBlocks.get("milk_fluid")).bucket(() -> Items.MILK_BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(1);
    }

    private static ForgeFlowingFluid.Properties chocolateProps() {
        return new ForgeFlowingFluid.Properties(CHOCOLATE_MILK_TYPE, CHOCOLATE_MILK_SOURCE, CHOCOLATE_MILK_FLOWING)
                .block(() -> (LiquidBlock) BtcfBlocks.get("chocolate_milk_fluid")).bucket(() -> BtcfItems.get("milk_chocolate_bucket"))
                .slopeFindDistance(2).levelDecreasePerBlock(1);
    }

    private static FluidType type(String texture) {
        ResourceLocation tex = new ResourceLocation(BtcfInfo.MOD_ID, texture);
        return new FluidType(FluidType.Properties.create().density(1030).viscosity(1200).canSwim(false).canDrown(false)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override
                    public ResourceLocation getStillTexture() {
                        return tex;
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return tex;
                    }
                });
            }
        };
    }

    /** Call from the mod constructor, before the registry event: gives the two spec blocks the fluid block class. */
    public static void installBlockHooks() {
        BtcfBlocks.overrideFactory("milk_fluid", p -> liquid(MILK_SOURCE, p));
        BtcfBlocks.overrideFactory("chocolate_milk_fluid", p -> liquid(CHOCOLATE_MILK_SOURCE, p));
        BtcfItems.overrideFactory("milk_chocolate_bucket", ChocolateMilkBucketItem::new);
    }

    private static Block liquid(Supplier<? extends FlowingFluid> fluid, net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
        return new LiquidBlock(fluid, p.noCollission().replaceable().liquid().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        installBlockHooks();
    }
}
