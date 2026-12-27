package io.github.neworangecatfish.oat.hiding;

import io.github.neworangecatfish.oat.drawing.SpriteUse;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Which block states hide what is behind them: a full cube whose six faces are all drawn with a texture that has no
 * see-through pixel. Judged from the loaded models and textures, so resource packs and other mods' blocks are covered, and
 * a block that only claims to be solid does not count. Game thread only.
 */
final class SolidBlocks {
    private final Map<BlockState, Boolean> known = new IdentityHashMap<>();
    private final Map<SpriteContents, Boolean> wholeSprites = new IdentityHashMap<>();

    /** After a resource reload. */
    void forget() {
        known.clear();
        wholeSprites.clear();
    }

    boolean solid(BlockState state) {
        if (!state.canOcclude()) {
            return false;
        }
        Boolean b = known.get(state);
        if (b == null) {
            // reading a face's texture here must not set it moving for good (drawing.textures)
            b = SpriteUse.quietly(() -> look(state));
            known.put(state, b);
        }
        return b;
    }

    private boolean look(BlockState state) {
        try {
            // A shape that depends on the block's surroundings cannot be judged from the state alone.
            if (state.getBlock().hasDynamicShape() || state.getRenderShape() != RenderShape.MODEL
                    || !state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                return false;
            }
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            RandomSource random = RandomSource.create();
            // Several seeds: a state can pick one of several models by where it stands.
            for (long seed = 0; seed < 4; seed++) {
                random.setSeed(seed * 0x9E3779B97F4A7C15L);
                ChunkRenderTypeSet layers = model.getRenderTypes(state, random, ModelData.EMPTY);
                if (layers.contains(RenderType.translucent()) || layers.contains(RenderType.tripwire())) {
                    return false;
                }
                for (Direction side : Direction.values()) {
                    random.setSeed(seed * 0x9E3779B97F4A7C15L);
                    if (!model.getQuads(state, side, random, ModelData.EMPTY, null).stream().anyMatch(q -> covers(q, side))) {
                        return false;
                    }
                }
            }
            return true;
        } catch (RuntimeException e) {
            // Another mod's block that cannot be judged counts as see-through.
            return false;
        }
    }

    /** A quad that fills the whole face of the cube with a texture without holes. */
    private boolean covers(BakedQuad quad, Direction side) {
        int[] data = quad.getVertices();
        int stride = data.length / 4;
        int axis = side.getAxis().ordinal();
        float plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        float minU = 1;
        float maxU = 0;
        float minV = 1;
        float maxV = 0;
        for (int i = 0; i < 4; i++) {
            float[] at = {Float.intBitsToFloat(data[i * stride]), Float.intBitsToFloat(data[i * stride + 1]),
                    Float.intBitsToFloat(data[i * stride + 2])};
            if (Math.abs(at[axis] - plane) > 1e-3f) {
                return false;
            }
            float u = at[axis == 0 ? 1 : 0];
            float v = at[axis == 2 ? 1 : 2];
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
            minV = Math.min(minV, v);
            maxV = Math.max(maxV, v);
        }
        return minU < 1e-3f && maxU > 0.999f && minV < 1e-3f && maxV > 0.999f && whole(quad.getSprite().contents());
    }

    private boolean whole(SpriteContents sprite) {
        return wholeSprites.computeIfAbsent(sprite, s -> s.getUniqueFrames().allMatch(frame -> {
            for (int x = 0; x < s.width(); x++) {
                for (int y = 0; y < s.height(); y++) {
                    if (s.isTransparent(frame, x, y)) {
                        return false;
                    }
                }
            }
            return true;
        }));
    }
}
