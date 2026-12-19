package io.github.neworangecatfish.btcf.gui;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;

/**
 * BTW's anvil is a crafting station: the 3 by 3 grid opens on it, drawn with BTW's own anvil picture (CraftingGuiAnvil extends
 * the workbench screen, read). Same menu type and logic as the vanilla crafting table, so the client needs no new class; the client
 * picks the BTW picture by the menu title ({@link GuiRegistry#ANVIL_TITLE_KEY}).
 */
public class AnvilCraftingMenu extends CraftingMenu {
    private final ContainerLevelAccess where;

    public AnvilCraftingMenu(int id, Inventory inv, ContainerLevelAccess where) {
        super(id, inv, where);
        this.where = where;
    }

    @Override
    public boolean stillValid(Player player) {
        return where.evaluate((level, pos) -> level.getBlockState(pos).is(BlockTags.ANVIL)
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
