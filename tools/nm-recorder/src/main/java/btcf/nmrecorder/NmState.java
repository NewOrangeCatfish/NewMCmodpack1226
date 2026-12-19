package btcf.nmrecorder;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads Nightmare Mode state by reflection, so this add-on needs no compile link to it
 * and still works (with an empty state) when Nightmare Mode is not installed.
 */
public final class NmState {
    private static final String NM = "btw.community.nightmaremode.NightmareMode";
    private static final String NMU = "com.itlesports.nightmaremode.util.NMUtils";
    private static final String NMEV = "com.itlesports.nightmaremode.util.elements.NMEvents$SimpleEvent";

    private static Class<?> nmClass;
    private static Class<?> utilClass;
    private static Class<?> eventClass;
    private static boolean looked;

    private NmState() {}

    private static void look() {
        if (looked) return;
        looked = true;
        nmClass = find(NM);
        utilClass = find(NMU);
        eventClass = find(NMEV);
    }

    private static Class<?> find(String n) {
        try {
            return Class.forName(n, false, NmState.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean present() {
        look();
        return nmClass != null;
    }

    /** All public static boolean / int / long / double / String fields of the NightmareMode class, plus NM event flags. */
    public static Map<String, Object> read() {
        look();
        Map<String, Object> out = new LinkedHashMap<>();
        if (nmClass == null) return out;
        try {
            for (Field f : nmClass.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (!Modifier.isStatic(mod) || Modifier.isFinal(mod) || !Modifier.isPublic(mod)) continue;
                Class<?> t = f.getType();
                if (t == boolean.class || t == Boolean.class || t == int.class || t == Integer.class
                        || t == long.class || t == double.class || t == float.class || t == String.class) {
                    out.put(f.getName(), f.get(null));
                }
            }
        } catch (Throwable t) {
            out.put("_error_fields", String.valueOf(t));
        }
        if (eventClass != null) {
            try {
                Object[] consts = eventClass.getEnumConstants();
                Method active = eventClass.getMethod("isActive");
                if (consts != null) {
                    for (Object c : consts) {
                        out.put("event." + ((Enum<?>) c).name(), active.invoke(c));
                    }
                }
            } catch (Throwable t) {
                out.put("_error_events", String.valueOf(t));
            }
        }
        return out;
    }

    /** Static call on NMUtils with one object argument, or null when it is not available. */
    public static Object util(String method, Class<?> argType, Object arg) {
        look();
        if (utilClass == null) return null;
        try {
            Method m = argType == null ? utilClass.getMethod(method) : utilClass.getMethod(method, argType);
            return argType == null ? m.invoke(null) : m.invoke(null, arg);
        } catch (Throwable t) {
            return null;
        }
    }
}
