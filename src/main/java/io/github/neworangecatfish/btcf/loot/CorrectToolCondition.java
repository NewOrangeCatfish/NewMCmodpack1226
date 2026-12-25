package io.github.neworangecatfish.btcf.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

/**
 * Loot condition {@code btcf:correct_tool}: the tool that broke the block is correct for it, meaning the right tool class
 * (the block's {@code mineable} tag) and a high enough tier (the {@code needs_*_tool} tags), the same test the game uses
 * for {@code requiresCorrectToolForDrops}. BTW drops a block's component items instead of the block when this fails.
 */
public final class CorrectToolCondition implements LootItemCondition {
    public static final CorrectToolCondition INSTANCE = new CorrectToolCondition();
    public static final LootItemConditionType TYPE = new LootItemConditionType(new Serializer<CorrectToolCondition>() {
        @Override
        public void serialize(JsonObject json, CorrectToolCondition value, JsonSerializationContext ctx) {}

        @Override
        public CorrectToolCondition deserialize(JsonObject json, JsonDeserializationContext ctx) {
            return INSTANCE;
        }
    });

    private CorrectToolCondition() {}

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.BLOCK_STATE, LootContextParams.TOOL);
    }

    @Override
    public boolean test(LootContext ctx) {
        if (StoneShovelRule.blocksDrops(ctx)) {
            return false;
        }
        BlockState state = ctx.getParamOrNull(LootContextParams.BLOCK_STATE);
        ItemStack tool = ctx.getParamOrNull(LootContextParams.TOOL);
        if (state == null || tool == null) return false;
        return tool.isCorrectToolForDrops(state);
    }
}
