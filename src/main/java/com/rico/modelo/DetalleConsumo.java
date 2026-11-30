package com.rico.modelo;

/** Cantidad tomada de un lote (origen de un rebanado o detalle de un despacho). */
public record DetalleConsumo(String idLote, int cantidad) { }
