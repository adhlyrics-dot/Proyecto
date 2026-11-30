package com.rico.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Conversiones seguras de datos que llegan del navegador y hash de contraseñas. */
public final class Datos {
    private Datos() { }

    /** Devuelve el entero o Integer.MIN_VALUE si no es válido (así falla cualquier validación >= 0 / >= 1). */
    public static int entero(Object o) {
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }

    public static String texto(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    public static String sha256(String texto) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
