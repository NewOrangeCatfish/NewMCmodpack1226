package btcf.nmrecorder;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tiny JSON object builder (no dependencies). Insertion order is kept. */
public final class Js {
    private final Map<String, Object> m = new LinkedHashMap<>();

    public static Js o() {
        return new Js();
    }

    public Js put(String k, Object v) {
        m.put(k, v);
        return this;
    }

    public Js putAll(Js other) {
        m.putAll(other.m);
        return this;
    }

    public boolean has(String k) {
        return m.containsKey(k);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        write(sb, m);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    static void write(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof Js) {
            write(sb, ((Js) v).m);
        } else if (v instanceof Map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<Object, Object> e : ((Map<Object, Object>) v).entrySet()) {
                if (!first) sb.append(',');
                first = false;
                str(sb, String.valueOf(e.getKey()));
                sb.append(':');
                write(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof Collection) {
            sb.append('[');
            boolean first = true;
            for (Object o : (Collection<Object>) v) {
                if (!first) sb.append(',');
                first = false;
                write(sb, o);
            }
            sb.append(']');
        } else if (v instanceof Double || v instanceof Float) {
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) sb.append("null");
            else sb.append(Math.round(d * 1000.0) / 1000.0);
        } else if (v instanceof Number || v instanceof Boolean) {
            sb.append(v);
        } else {
            str(sb, String.valueOf(v));
        }
    }

    static void str(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }
}
