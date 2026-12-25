package io.github.neworangecatfish.btcf.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Loot condition {@code btcf:tool_can_harvest}: the tool that broke the block could harvest ANOTHER block, named in the
 * {@code block} field. That tests the tool's tier without naming tool items, so it also works for tools from other
 * mods (Tinkers' Construct tools answer through {@code isCorrectToolForDrops}). Example: {@code "block":
 * "minecraft:diamond_ore"} asks for an iron-tier tool or better.
 */
public final class ToolCanHarvestCondition implements LootItemCondition {
    public static final LootItemConditionType TYPE = new LootItemConditionType(new Serializer<ToolCanHarvestCondition>() {
        @Override
        public void serialize(JsonObject json, ToolCanHarvestCondition value, JsonSerializationContext ctx) {
            json.addProperty("block", value.blockId.toString());
        }

        @Override
        public ToolCanHarvestCondition deserialize(JsonObject json, JsonDeserializationContext ctx) {
            return new ToolCanHarvestCondition(new ResourceLocation(GsonHelper.getAsString(json, "block")));
        }
    });

    private final ResourceLocation blockId;

    public ToolCanHarvestCondition(ResourceLocation blockId) {
        this.blockId = blockId;
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.TOOL);
    }

    @Override
    public boolean test(LootContext ctx) {
        ItemStack tool = ctx.getParamOrNull(LootContextParams.TOOL);
        Block block = ForgeRegistries.BLOCKS.getValue(blockId);
        if (tool == null || block == null) return false;
        BlockState state = block.defaultBlockState();
        return tool.isCorrectToolForDrops(state);
    }
}
