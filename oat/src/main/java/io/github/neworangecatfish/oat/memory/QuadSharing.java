package io.github.neworangecatfish.oat.memory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.mixin.memory.shared_quads.BakedModelWrapperAccessor;
import io.github.neworangecatfish.oat.mixin.memory.shared_quads.BakedQuadAccessor;
import io.github.neworangecatfish.oat.mixin.memory.shared_quads.MultiPartBakedModelAccessor;
import io.github.neworangecatfish.oat.mixin.memory.shared_quads.SimpleBakedModelAccessor;
import io.github.neworangecatfish.oat.mixin.memory.shared_quads.WeightedBakedModelAccessor;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;

/**
 * After all block and item models are built (and other mods have changed what they wanted): faces with exactly the same
 * corner data keep one copy of it, and face lists are cut to size. Done at this late point so that nothing still edits the
 * data while the models are being made. Models of other mods' own kinds are left as they are.
 */
@Mod.EventBusSubscriber(modid = "oat", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class QuadSharing {
    private final ObjectOpenCustomHashSet<int[]> data = new ObjectOpenCustomHashSet<>(new Hash.Strategy<int[]>() {
        @Override
        public int hashCode(int[] a) {
            return Arrays.hashCode(a);
        }

        @Override
        public boolean equals(int[] a, int[] b) {
            return Arrays.equals(a, b);
        }
    });
    private final Set<BakedModel> seen = Collections.newSetFromMap(new IdentityHashMap<>());
    private int faces;

    private QuadSharing() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBaked(ModelEvent.BakingCompleted event) {
        if (!OatSwitches.on("memory.shared_quads")) {
            return;
        }
        long start = System.nanoTime();
        QuadSharing pass = new QuadSharing();
        event.getModels().values().forEach(pass::model);
        LogManager.getLogger("oat").info("{} model faces share {} sets of corner data ({} ms)", pass.faces, pass.data.size(),
                (System.nanoTime() - start) / 1_000_000);
    }

    private void model(BakedModel model) {
        if (model == null || !seen.add(model)) {
            return;
        }
        if (model instanceof SimpleBakedModel) {
            SimpleBakedModelAccessor simple = (SimpleBakedModelAccessor) model;
            list(simple.oat$unculled());
            simple.oat$culled().values().forEach(this::list);
        } else if (model instanceof MultiPartBakedModel) {
            ((MultiPartBakedModelAccessor) model).oat$parts().forEach(p -> model(p.getRight()));
        } else if (model instanceof WeightedBakedModel) {
            ((WeightedBakedModelAccessor) model).oat$choices().forEach(c -> model(c.getData()));
        } else if (model instanceof BakedModelWrapper<?>) {
            model(((BakedModelWrapperAccessor) model).oat$inner());
        }
    }

    private void list(List<BakedQuad> quads) {
        if (quads == null) {
            return;
        }
        for (BakedQuad quad : quads) {
            BakedQuadAccessor q = (BakedQuadAccessor) quad;
            int[] mine = q.oat$vertices();
            int[] kept = data.addOrGet(mine);
            if (kept != mine) {
                q.oat$setVertices(kept);
            }
            faces++;
        }
        if (quads instanceof ArrayList<BakedQuad> grown) {
            grown.trimToSize();
        }
    }
}
