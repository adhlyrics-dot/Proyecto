package com.rico.modelo;

import java.time.LocalDate;

/** Lote de la cámara de Graneles: vence solo por las horas de vida útil configuradas. */
public class LoteGranel extends Lote {

    public LoteGranel(String id, String producto, String categoria, int bandejas, int saldo,
                      long ms, LocalDate fechaProd, String inspeccion, boolean baja, String motivo) {
        super(id, producto, categoria, bandejas, saldo, ms, fechaProd, inspeccion, baja, motivo);
    }

    @Override
    public String getCamara() { return "Graneles"; }

    @Override
    public boolean estaVencido(Configuracion cfg, long ahora) {
        return vencidoPorHoras(cfg, ahora);
    }
}
