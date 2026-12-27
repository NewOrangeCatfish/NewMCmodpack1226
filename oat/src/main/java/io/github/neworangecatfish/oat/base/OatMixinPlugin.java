package io.github.neworangecatfish.oat.base;

import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Applies a mixin only when its switch is on. The switch is read from the mixin's package:
 * {@code oat.mixin.<part>.<fix>.SomeMixin} belongs to "part.fix". A mixin without a declared switch is never applied.
 */
public class OatMixinPlugin implements IMixinConfigPlugin {
    private static final String ROOT = "io.github.neworangecatfish.oat.mixin.";

    /** "part.fix" for a mixin class name, or null when the class is not placed in a part and fix package. */
    public static String keyOf(String mixinClassName) {
        if (!mixinClassName.startsWith(ROOT)) {
            return null;
        }
        String[] path = mixinClassName.substring(ROOT.length()).split("\\.");
        return path.length < 3 ? null : path[0] + "." + path[1];
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String key = keyOf(mixinClassName);
        if (key == null || !OatSwitches.get().declared(key)) {
            LogManager.getLogger("oat").error("Mixin {} has no switch and is left out. See oat/README.md.", mixinClassName);
            return false;
        }
        return OatSwitches.on(key);
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
