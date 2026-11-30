package com.rico.modelo;

import java.util.LinkedHashMap;
import java.util.Map;

/** Vida útil por cámara (en días) y margen de alerta crítica (en horas). */
public class Configuracion {
    private int diasGraneles;
    private int diasRebanados;
    private int margen;

    public Configuracion(int diasGraneles, int diasRebanados, int margen) {
        this.diasGraneles = diasGraneles;
        this.diasRebanados = diasRebanados;
        this.margen = margen;
    }

    public int dias(String camara) {
        return "Graneles".equals(camara) ? diasGraneles : diasRebanados;
    }

    public int getMargen() { return margen; }

    /** Formato que espera el HTML: {margen, Graneles:{dias}, Rebanados:{dias}} */
    public Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("margen", margen);
        m.put("Graneles", Map.of("dias", diasGraneles));
        m.put("Rebanados", Map.of("dias", diasRebanados));
        return m;
    }
}
