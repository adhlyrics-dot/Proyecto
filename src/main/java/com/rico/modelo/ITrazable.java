package com.rico.modelo;

import java.util.List;
import java.util.stream.Collectors;

/** Contrato de todo lo que se puede rastrear hacia atrás (Rebanado -> Graneles). */
public interface ITrazable {
    String getId();

    List<DetalleConsumo> getOrigen();

    default String trazar() {
        if (getOrigen().isEmpty()) return getId() + " (sin origen registrado)";
        return getId() + " <- " + getOrigen().stream()
                .map(o -> o.idLote() + "(" + o.cantidad() + ")")
                .collect(Collectors.joining(", "));
    }
}
