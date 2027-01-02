package io.github.neworangecatfish.btcf.side;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Checks every mixin of the mod against the class it changes, without starting the game. A wrong injector compiles, and a
 * client mixin is never applied by the headless server, so only a real client would notice: a gloom night mixin aimed at
 * {@code Level.getSkyDarken()} (int, no argument) instead of {@code ClientLevel.getSkyDarken(float)} stopped every client at
 * startup while all server tests passed. So did an {@code @ModifyArgs}, which Forge cannot run. Class files are read as bytes, never loaded, so client classes are fine here.
 */
class MixinTargetGuardTest {
    private static final String ANNOTATIONS = "Lorg/spongepowered/asm/mixin/";
    private static final String INJECT = ANNOTATIONS + "injection/Inject;";
    private static final String REDIRECT = ANNOTATIONS + "injection/Redirect;";
    private static final String SHADOW = ANNOTATIONS + "Shadow;";
    private static final String PSEUDO = ANNOTATIONS + "Pseudo;";
    private static final String MODIFY_ARGS = ANNOTATIONS + "injection/ModifyArgs;";
    private static final String CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    private static final Map<Integer, String> BOXED = Map.of(Type.BOOLEAN, "java/lang/Boolean", Type.BYTE, "java/lang/Byte",
            Type.CHAR, "java/lang/Character", Type.SHORT, "java/lang/Short", Type.INT, "java/lang/Integer",
            Type.LONG, "java/lang/Long", Type.FLOAT, "java/lang/Float", Type.DOUBLE, "java/lang/Double");

    private final List<String> bad = new ArrayList<>();
    private int injectors;

    @Test
    void everyMixinMemberFitsItsTarget() throws IOException {
        Path root = Path.of(System.getProperty("user.dir"));
        var config = JsonParser.parseString(Files.readString(root.resolve("src/main/resources/btcf.mixins.json"))).getAsJsonObject();
        Path classes = root.resolve("build/sourceSets/main").resolve(config.get("package").getAsString().replace('.', '/'));
        List<String> names = new ArrayList<>();
        for (String list : new String[] {"mixins", "client", "server"}) {
            if (config.has(list)) config.getAsJsonArray(list).forEach(e -> names.add(e.getAsString()));
        }
        for (String name : names) {
            ClassNode mixin = parse(Files.readAllBytes(classes.resolve(name + ".class")));
            for (String target : targets(mixin)) {
                // Another mod's class (a @Pseudo mixin) is not on the test classpath; the run with that mod installed
                // checks it (SwordBlockGameTests.tinkersSwordsBlock with REAL_MODS=tinkers).
                if (annotation(mixin.invisibleAnnotations, PSEUDO) != null && target.startsWith("slimeknights/")) continue;
                check(name, mixin, load(target));
            }
        }
        assertFalse(injectors < 50, "checked too few injectors: " + injectors);
        assertEquals(List.of(), bad, "mixin members that do not fit their target class");
    }

    private void check(String name, ClassNode mixin, ClassNode target) {
        for (var field : mixin.fields) {
            if (annotation(field.visibleAnnotations, SHADOW) == null && annotation(field.invisibleAnnotations, SHADOW) == null) continue;
            if (target.fields.stream().noneMatch(f -> f.name.equals(field.name) && f.desc.equals(field.desc))) {
                bad.add(name + ": no field " + field.name + " " + field.desc + " in " + target.name);
            }
        }
        for (MethodNode handler : mixin.methods) {
            List<AnnotationNode> all = new ArrayList<>();
            if (handler.visibleAnnotations != null) all.addAll(handler.visibleAnnotations);
            if (handler.invisibleAnnotations != null) all.addAll(handler.invisibleAnnotations);
            for (AnnotationNode a : all) {
                if (a.desc.equals(MODIFY_ARGS)) {
                    // the Args class Mixin generates cannot be loaded under Forge: NoClassDefFoundError when the target runs
                    bad.add(name + "." + handler.name + ": @ModifyArgs does not work on Forge, use @ModifyArg");
                }
                if (a.desc.equals(SHADOW)) {
                    if (target.methods.stream().noneMatch(m -> m.name.equals(handler.name) && m.desc.equals(handler.desc))) {
                        bad.add(name + ": no method " + handler.name + handler.desc + " in " + target.name);
                    }
                } else if (a.desc.startsWith(ANNOTATIONS + "injection/") && value(a, "method") != null) {
                    for (Object selector : (List<?>) value(a, "method")) {
                        injector(name + "." + handler.name, handler, a, target, (String) selector);
                    }
                }
            }
        }
    }

    private void injector(String where, MethodNode handler, AnnotationNode a, ClassNode target, String selector) {
        injectors++;
        int paren = selector.indexOf('(');
        String methodName = paren < 0 ? selector : selector.substring(0, paren);
        MethodNode method = target.methods.stream()
                .filter(m -> m.name.equals(methodName) && (paren < 0 || m.desc.equals(selector.substring(paren))))
                .findFirst().orElse(null);
        if (method == null) {
            bad.add(where + ": no method " + selector + " in " + target.name);
            return;
        }
        boolean handlerStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        boolean methodStatic = (method.access & Opcodes.ACC_STATIC) != 0;
        if (methodStatic && !handlerStatic) {
            bad.add(where + ": handler must be static for " + target.name + "." + method.name);
        }
        for (Object at : atList(a)) {
            AnnotationNode point = (AnnotationNode) at;
            String member = (String) value(point, "target");
            if (member == null) continue;
            AbstractInsnNode insn = find(method, member);
            if (insn == null) {
                bad.add(where + ": " + method.name + " never uses " + member);
            } else if (a.desc.equals(REDIRECT) && insn instanceof MethodInsnNode call) {
                redirect(where, handler, method, call);
            }
        }
        if (a.desc.equals(INJECT)) {
            inject(where, handler, a, method);
        }
    }

    private void inject(String where, MethodNode handler, AnnotationNode a, MethodNode method) {
        Type[] params = Type.getArgumentTypes(handler.desc);
        Type[] wanted = Type.getArgumentTypes(method.desc);
        Type returns = Type.getReturnType(method.desc);
        String callback = returns.getSort() == Type.VOID ? CI : CI + "Returnable";
        boolean onlyCallback = params.length == 1 && params[0].getInternalName().equals(callback);
        boolean full = params.length > wanted.length && Arrays.equals(Arrays.copyOf(params, wanted.length), wanted)
                && params[wanted.length].getSort() == Type.OBJECT && params[wanted.length].getInternalName().equals(callback)
                && (params.length == wanted.length + 1 || value(a, "locals") != null);
        if (!onlyCallback && !full) {
            bad.add(where + ": " + handler.desc + " does not fit " + method.name + method.desc);
            return;
        }
        String boxed = BOXED.get(returns.getSort());
        if (boxed != null && handler.signature != null && !handler.signature.contains("CallbackInfoReturnable<L" + boxed + ";>")) {
            bad.add(where + ": CallbackInfoReturnable type does not fit " + method.name + method.desc);
        }
    }

    private void redirect(String where, MethodNode handler, MethodNode method, MethodInsnNode call) {
        List<Type> wanted = new ArrayList<>();
        if (call.getOpcode() != Opcodes.INVOKESTATIC) wanted.add(Type.getObjectType(call.owner));
        wanted.addAll(List.of(Type.getArgumentTypes(call.desc)));
        List<Type> withTargetArgs = new ArrayList<>(wanted);
        withTargetArgs.addAll(List.of(Type.getArgumentTypes(method.desc)));
        List<Type> params = List.of(Type.getArgumentTypes(handler.desc));
        boolean argsFit = params.equals(wanted) || (params.size() > wanted.size() && params.size() <= withTargetArgs.size()
                && params.equals(withTargetArgs.subList(0, params.size())));
        if (!argsFit || !Type.getReturnType(handler.desc).equals(Type.getReturnType(call.desc))) {
            bad.add(where + ": " + handler.desc + " does not fit the redirected call " + call.owner + "." + call.name + call.desc);
        }
    }

    /** The first instruction of the method that matches an {@code @At(target = "Lowner;name(desc)")} or {@code "Lowner;name:desc"}. */
    private static AbstractInsnNode find(MethodNode method, String member) {
        int semi = member.indexOf(';');
        String owner = member.substring(1, semi);
        String rest = member.substring(semi + 1);
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode m && m.owner.equals(owner) && rest.equals(m.name + m.desc)) return insn;
            if (insn instanceof FieldInsnNode f && f.owner.equals(owner) && rest.equals(f.name + ":" + f.desc)) return insn;
        }
        return null;
    }

    private static List<?> atList(AnnotationNode injector) {
        Object at = value(injector, "at");
        if (at == null) return List.of();
        return at instanceof List<?> list ? list : List.of(at);
    }

    private static List<String> targets(ClassNode mixin) {
        AnnotationNode a = annotation(mixin.invisibleAnnotations, ANNOTATIONS + "Mixin;");
        List<String> out = new ArrayList<>();
        if (a == null) return out;
        if (value(a, "value") instanceof List<?> types) types.forEach(t -> out.add(((Type) t).getInternalName()));
        if (value(a, "targets") instanceof List<?> strings) strings.forEach(s -> out.add(((String) s).replace('.', '/')));
        return out;
    }

    private static AnnotationNode annotation(List<AnnotationNode> list, String desc) {
        if (list == null) return null;
        return list.stream().filter(a -> a.desc.equals(desc)).findFirst().orElse(null);
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (a.values.get(i).equals(key)) return a.values.get(i + 1);
        }
        return null;
    }

    private static ClassNode load(String internalName) throws IOException {
        try (InputStream in = MixinTargetGuardTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            if (in == null) throw new IOException("target class not on the test classpath: " + internalName);
            return parse(in.readAllBytes());
        }
    }

    private static ClassNode parse(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
        return node;
    }
}
