package com.rico.util;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lector y escritor JSON mínimo (sin librerías externas). Objetos -> Map, arreglos -> List. */
public final class Json {
    private final String s;
    private int i;

    private Json(String s) { this.s = s; }

    // ------------------------------ LEER ------------------------------
    public static Object leer(String texto) {
        Json p = new Json(texto);
        p.ws();
        Object v = p.valor();
        p.ws();
        if (p.i != p.s.length()) throw p.error("texto sobrante");
        return v;
    }

    private IllegalArgumentException error(String m) {
        return new IllegalArgumentException("JSON inválido (" + m + ") en posición " + i);
    }

    private char ver() { return i < s.length() ? s.charAt(i) : '\0'; }

    private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

    private void esperar(char c) {
        if (ver() != c) throw error("se esperaba '" + c + "'");
        i++;
    }

    private Object valor() {
        switch (ver()) {
            case '{': return objeto();
            case '[': return arreglo();
            case '"': return cadena();
            case 't': return literal("true", Boolean.TRUE);
            case 'f': return literal("false", Boolean.FALSE);
            case 'n': return literal("null", null);
            default:  return numero();
        }
    }

    private Object literal(String t, Object v) {
        if (!s.startsWith(t, i)) throw error("literal");
        i += t.length();
        return v;
    }

    private Map<String, Object> objeto() {
        Map<String, Object> m = new LinkedHashMap<>();
        esperar('{'); ws();
        if (ver() == '}') { i++; return m; }
        while (true) {
            ws(); String k = cadena(); ws(); esperar(':'); ws();
            m.put(k, valor()); ws();
            if (ver() == ',') { i++; continue; }
            esperar('}');
            return m;
        }
    }

    private java.util.List<Object> arreglo() {
        java.util.List<Object> l = new java.util.ArrayList<>();
        esperar('['); ws();
        if (ver() == ']') { i++; return l; }
        while (true) {
            ws(); l.add(valor()); ws();
            if (ver() == ',') { i++; continue; }
            esperar(']');
            return l;
        }
    }

    private String cadena() {
        esperar('"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (i >= s.length()) throw error("cadena sin cerrar");
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c != '\\') { sb.append(c); continue; }
            char e = ver(); i++;
            switch (e) {
                case 'n': sb.append('\n'); break;
                case 't': sb.append('\t'); break;
                case 'r': sb.append('\r'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'u':
                    if (i + 4 > s.length()) throw error("unicode");
                    sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                    break;
                default: sb.append(e); // \" \\ \/
            }
        }
    }

    private Object numero() {
        int ini = i;
        while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
        String t = s.substring(ini, i);
        try {
            if (t.isEmpty()) throw error("valor inesperado");
            return (t.contains(".") || t.contains("e") || t.contains("E")) ? (Object) Double.parseDouble(t) : (Object) Long.parseLong(t);
        } catch (NumberFormatException e) {
            throw error("número");
        }
    }

    // ------------------------------ ESCRIBIR ------------------------------
    public static String aJson(Object o) {
        StringBuilder sb = new StringBuilder();
        escribir(sb, o);
        return sb.toString();
    }

    private static void escribir(StringBuilder sb, Object o) {
        if (o == null) {
            sb.append("null");
        } else if (o instanceof String t) {
            texto(sb, t);
        } else if (o instanceof Boolean || o instanceof Integer || o instanceof Long) {
            sb.append(o);
        } else if (o instanceof Number n) {
            double d = n.doubleValue();
            sb.append(Double.isNaN(d) || Double.isInfinite(d) ? "null" : n.toString());
        } else if (o instanceof Map<?, ?> m) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!primero) sb.append(',');
                primero = false;
                texto(sb, String.valueOf(e.getKey()));
                sb.append(':');
                escribir(sb, e.getValue());
            }
            sb.append('}');
        } else if (o instanceof Iterable<?> it) {
            sb.append('[');
            boolean primero = true;
            for (Object x : it) {
                if (!primero) sb.append(',');
                primero = false;
                escribir(sb, x);
            }
            sb.append(']');
        } else {
            texto(sb, String.valueOf(o));
        }
    }

    private static void texto(StringBuilder sb, String t) {
        sb.append('"');
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c);
            }
        }
        sb.append('"');
    }
}
