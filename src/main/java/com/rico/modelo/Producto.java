package com.rico.modelo;

import java.util.LinkedHashMap;
import java.util.Map;

/** Producto del catálogo. */
public class Producto {
    private final String codigo;
    private final String nombre;
    private final String categoria;

    public Producto(String codigo, String nombre, String categoria) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }

    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("producto", nombre);
        m.put("categoria", categoria);
        return m;
    }
}
