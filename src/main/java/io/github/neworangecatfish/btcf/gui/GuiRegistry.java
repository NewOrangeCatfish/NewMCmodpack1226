package io.github.neworangecatfish.btcf.gui;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * BTW's own screens: the hamper (3 by 3), the anvil crafting grid and the name tag rename screen. The anvil and the name tag
 * open BTW's menus instead of the vanilla repair screen (BTW does not use the vanilla anvil menu, read).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class GuiRegistry {
    private GuiRegistry() {}

    public static final String ANVIL_TITLE_KEY = "container.btcf.anvil_crafting";
    public static final String RENAME_TITLE_KEY = "container.btcf.rename";

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);
    public static final RegistryObject<MenuType<HamperMenu>> HAMPER_MENU =
            MENUS.register("hamper", () -> new MenuType<>(HamperMenu::new, FeatureFlags.VANILLA_SET));
    public static final RegistryObject<MenuType<RenameMenu>> RENAME_MENU =
            MENUS.register("rename", () -> new MenuType<>(RenameMenu::new, FeatureFlags.VANILLA_SET));

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(BtcfInfo.MOD_ID, "gui"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    /** Text field of the rename screen to the server. */
    public record RenameMessage(String name) {
        void encode(FriendlyByteBuf buf) {
            buf.writeUtf(name, RenameMenu.MAX_NAME + 10);
        }

        static RenameMessage decode(FriendlyByteBuf buf) {
            return new RenameMessage(buf.readUtf(RenameMenu.MAX_NAME + 10));
        }
    }

    static {
        CHANNEL.messageBuilder(RenameMessage.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RenameMessage::encode).decoder(RenameMessage::decode)
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null && sender.containerMenu instanceof RenameMenu menu) {
                        menu.setName(msg.name());
                    }
                    ctx.get().setPacketHandled(true);
                }).add();
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    /** Right click on an anvil opens the crafting grid (sneak keeps placing blocks). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void anvil(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        if (!level.getBlockState(pos).is(BlockTags.ANVIL) || event.getEntity().isSecondaryUseActive()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        // BTW AnvilBlock.onActivated: nothing opens while a block with a large solid centre sits on top of the anvil
        BlockPos above = pos.above();
        boolean covered = level.getBlockState(above).isFaceSturdy(level, above, net.minecraft.core.Direction.DOWN);
        if (!covered && !level.isClientSide && event.getEntity() instanceof ServerPlayer player) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new AnvilCraftingMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                    Component.translatable(ANVIL_TITLE_KEY)));
        }
    }

    /** A name tag used on nothing opens the rename screen (BTW NameTagItem); naming a mob stays as in vanilla. */
    @SubscribeEvent
    public static void nameTag(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.NAME_TAG)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide && event.getEntity() instanceof ServerPlayer player) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new RenameMenu(id, inv), Component.translatable(RENAME_TITLE_KEY)));
        }
    }

}
