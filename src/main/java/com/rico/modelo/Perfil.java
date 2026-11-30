package com.rico.modelo;

import java.util.Arrays;

/** Perfiles de usuario del sistema. */
public enum Perfil {
    OBRERO("Obrero"),
    OPERADOR("Operador"),
    SUPER_USUARIO("Super Usuario");

    private final String etiqueta;

    Perfil(String etiqueta) { this.etiqueta = etiqueta; }

    public String etiqueta() { return etiqueta; }

    public boolean puedeOperar() { return this != OBRERO; }

    public static Perfil desde(String texto) {
        return Arrays.stream(values())
                .filter(p -> p.etiqueta.equals(texto))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Perfil desconocido: " + texto));
    }
}
