package com.rico.modelo;

import com.rico.util.Fechas;

import java.time.LocalDate;

/** Lote de Rebanados: además de la vida útil, no puede pasar de 7 días desde su fecha de producción. */
public class LoteRebanado extends Lote {
    private static final long SIETE_DIAS = 7L * 24 * 3_600_000L;

    public LoteRebanado(String id, String producto, String categoria, int bandejas, int saldo,
                        long ms, LocalDate fechaProd, String inspeccion, boolean baja, String motivo) {
        super(id, producto, categoria, bandejas, saldo, ms, fechaProd, inspeccion, baja, motivo);
    }

    @Override
    public String getCamara() { return "Rebanados"; }

    @Override
    public boolean estaVencido(Configuracion cfg, long ahora) {
        boolean productoVencido = ahora - Fechas.inicioDia(getFechaProd()) >= SIETE_DIAS;
        return vencidoPorHoras(cfg, ahora) || productoVencido;
    }
}
