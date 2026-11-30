package com.rico.modelo;

import com.rico.util.Fechas;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de la bitácora de auditoría. */
public class Movimiento {
    private final long id;
    private final long ms;
    private final String usuario;
    private final String perfil;
    private final String accion;
    private final String detalle;

    public Movimiento(long id, long ms, String usuario, String perfil, String accion, String detalle) {
        this.id = id;
        this.ms = ms;
        this.usuario = usuario;
        this.perfil = perfil;
        this.accion = accion;
        this.detalle = detalle;
    }

    public long getId() { return id; }
    public long getMs() { return ms; }
    public String getUsuario() { return usuario; }
    public String getPerfil() { return perfil; }
    public String getAccion() { return accion; }
    public String getDetalle() { return detalle; }

    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ms", ms);
        m.put("fecha", Fechas.formato(ms));
        m.put("usuario", usuario);
        m.put("perfil", perfil);
        m.put("accion", accion);
        m.put("detalle", detalle);
        return m;
    }
}
