package com.rico.modelo;

import com.rico.excepcion.NegocioException;
import com.rico.util.Fechas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Clase abstracta: un lote de producto. Define lo común (atributos encapsulados, saldo, estado)
 * y deja a las subclases la regla de vencimiento (polimorfismo).
 */
public abstract class Lote implements ITrazable, IAuditable {
    private static final long HORA = 3_600_000L;

    private final String id;
    private String producto;
    private String categoria;
    private int bandejas;
    private int saldo;
    private long ms;                 // fecha/hora de entrada
    private LocalDate fechaProd;
    private String inspeccion;       // Conforme | Observado
    private boolean baja;
    private String motivo;
    private final List<DetalleConsumo> origen = new ArrayList<>();

    protected Lote(String id, String producto, String categoria, int bandejas, int saldo,
                   long ms, LocalDate fechaProd, String inspeccion, boolean baja, String motivo) {
        this.id = id;
        this.producto = producto;
        this.categoria = categoria;
        this.bandejas = bandejas;
        this.saldo = saldo;
        this.ms = ms;
        this.fechaProd = fechaProd;
        this.inspeccion = inspeccion;
        this.baja = baja;
        this.motivo = motivo;
    }

    /** Fábrica: devuelve LoteGranel o LoteRebanado según la cámara. */
    public static Lote crear(String camara, String id, String producto, String categoria, int bandejas, int saldo,
                             long ms, LocalDate fechaProd, String inspeccion, boolean baja, String motivo) {
        if ("Graneles".equals(camara)) {
            return new LoteGranel(id, producto, categoria, bandejas, saldo, ms, fechaProd, inspeccion, baja, motivo);
        }
        return new LoteRebanado(id, producto, categoria, bandejas, saldo, ms, fechaProd, inspeccion, baja, motivo);
    }

    // ---- Métodos abstractos (cada cámara los implementa a su manera) ----
    public abstract String getCamara();

    public abstract boolean estaVencido(Configuracion cfg, long ahora);

    // ---- Lógica común ----
    protected boolean vencidoPorHoras(Configuracion cfg, long ahora) {
        return (double) (ahora - ms) / HORA >= cfg.dias(getCamara()) * 24.0;
    }

    /** Un lote está habilitado para despacho si es conforme, tiene saldo, está vigente y no fue dado de baja. */
    public boolean habilitado(Configuracion cfg, long ahora) {
        return !baja && saldo > 0 && "Conforme".equals(inspeccion) && !estaVencido(cfg, ahora);
    }

    public String getEstado() {
        return baja ? "BAJA" : saldo <= 0 ? "CERRADA" : "ABIERTA";
    }

    public int consumido() { return bandejas - saldo; }

    public int numero() { return Integer.parseInt(id.substring(2)); }

    public void consumir(int cantidad) {
        if (cantidad > saldo) throw new NegocioException("Saldo insuficiente en el lote " + id + ".");
        saldo -= cantidad;
    }

    public void restituir(int cantidad) { saldo += cantidad; }

    @Override
    public String resumenAuditoria() {
        return id + " " + producto + " x" + bandejas;
    }

    // ---- Getters / setters ----
    @Override public String getId() { return id; }
    @Override public List<DetalleConsumo> getOrigen() { return origen; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public int getBandejas() { return bandejas; }
    public void setBandejas(int bandejas) { this.bandejas = bandejas; }
    public int getSaldo() { return saldo; }
    public void setSaldo(int saldo) { this.saldo = saldo; }
    public long getMs() { return ms; }
    public void setMs(long ms) { this.ms = ms; }
    public LocalDate getFechaProd() { return fechaProd; }
    public void setFechaProd(LocalDate fechaProd) { this.fechaProd = fechaProd; }
    public String getInspeccion() { return inspeccion; }
    public void setInspeccion(String inspeccion) { this.inspeccion = inspeccion; }
    public boolean isBaja() { return baja; }
    public String getMotivo() { return motivo; }

    public void darDeBaja(String motivo) {
        this.baja = true;
        this.motivo = motivo;
    }

    /** Formato que espera el HTML. */
    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("camara", getCamara());
        m.put("producto", producto);
        m.put("categoria", categoria);
        m.put("bandejas", bandejas);
        m.put("saldo", saldo);
        m.put("ms", ms);
        m.put("fp", fechaProd.toString());
        m.put("inspeccion", inspeccion);
        m.put("baja", baja);
        m.put("motivo", motivo == null ? "" : motivo);
        List<Map<String, Object>> orig = new ArrayList<>();
        for (DetalleConsumo o : origen) orig.add(Map.of("id", o.idLote(), "cant", o.cantidad()));
        m.put("orig", orig);
        m.put("fecha", Fechas.formato(ms));
        m.put("estado", getEstado());
        return m;
    }
}
