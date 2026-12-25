package io.github.neworangecatfish.btcf;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Forge's event bus names the wrapper it generates for a handler after package, simple class name, method name and event name. Two nested
 * classes with the same simple name in one package (say {@code CowUdder.Register.addLayers} and {@code HungerSkins.Register.addLayers})
 * therefore get one wrapper: the first handler runs twice and the second never runs, with no error. This lost the hungry animal and
 * skeleton variant skins.
 */
class EventHandlerNameTest {
    @Test
    void noTwoEventHandlersShareAGeneratedName() throws IOException, URISyntaxException {
        Path root = Path.of(BtcfInfo.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Map<String, List<String>> handlers = new TreeMap<>();
        List<Path> classes;
        try (Stream<Path> files = Files.walk(root)) {
            classes = files.filter(f -> f.toString().endsWith(".class")).sorted().toList();
        }
        for (Path file : classes) {
            ClassNode node = new ClassNode();
            try (InputStream in = Files.newInputStream(file)) {
                new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            }
            for (MethodNode method : node.methods) {
                if (subscribes(method)) {
                    int slash = node.name.lastIndexOf('/');
                    String simple = node.name.substring(Math.max(slash, node.name.lastIndexOf('$')) + 1);
                    String event = Type.getArgumentTypes(method.desc)[0].getInternalName();
                    String eventSimple = event.substring(Math.max(event.lastIndexOf('/'), event.lastIndexOf('$')) + 1);
                    String key = node.name.substring(0, slash) + " " + simple + "." + method.name + "(" + eventSimple + ")";
                    handlers.computeIfAbsent(key, k -> new ArrayList<>()).add(node.name.substring(slash + 1));
                }
            }
        }
        assertTrue(handlers.size() > 100, "only " + handlers.size() + " handlers found under " + root);
        List<String> clashes = handlers.entrySet().stream().filter(e -> e.getValue().size() > 1)
                .map(e -> e.getKey() + " in " + e.getValue()).toList();
        assertEquals(List.of(), clashes, "rename one class of each pair, or only one of the two ever runs");
    }

    private static boolean subscribes(MethodNode method) {
        if (method.visibleAnnotations == null) return false;
        for (AnnotationNode a : method.visibleAnnotations) {
            if (a.desc.equals("Lnet/minecraftforge/eventbus/api/SubscribeEvent;")) return true;
        }
        return false;
    }
}
