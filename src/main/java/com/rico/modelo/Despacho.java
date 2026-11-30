package com.rico.modelo;

import com.rico.util.Fechas;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Salida de producto. Guarda de qué lotes se descontó (PEPS). */
public class Despacho implements IAuditable {
    private final String id;
    private final long ms;
    private final String camara;
    private final String producto;
    private final String usuario;
    private final String perfil;
    private final int cantidad;
    private final List<DetalleConsumo> detalle = new ArrayList<>();

    public Despacho(String id, long ms, String camara, String producto, String usuario, String perfil, int cantidad) {
        this.id = id;
        this.ms = ms;
        this.camara = camara;
        this.producto = producto;
        this.usuario = usuario;
        this.perfil = perfil;
        this.cantidad = cantidad;
    }

    public String getId() { return id; }
    public long getMs() { return ms; }
    public String getCamara() { return camara; }
    public String getProducto() { return producto; }
    public String getUsuario() { return usuario; }
    public String getPerfil() { return perfil; }
    public int getCantidad() { return cantidad; }
    public List<DetalleConsumo> getDetalle() { return detalle; }

    @Override
    public String resumenAuditoria() {
        return id + " " + producto + " x" + cantidad;
    }

    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("ms", ms);
        m.put("fecha", Fechas.formato(ms));
        m.put("camara", camara);
        m.put("producto", producto);
        m.put("usuario", usuario);
        m.put("perfil", perfil);
        m.put("cantidad", cantidad);
        List<Map<String, Object>> det = new ArrayList<>();
        for (DetalleConsumo d : detalle) det.add(Map.of("id", d.idLote(), "cant", d.cantidad()));
        m.put("detalle", det);
        return m;
    }
}
