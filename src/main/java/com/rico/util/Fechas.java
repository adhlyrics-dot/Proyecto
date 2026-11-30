package com.rico.util;

import com.rico.excepcion.NegocioException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Utilidades de fecha y hora (siempre en horario de Lima, UTC-5). */
public final class Fechas {
    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yy, HH:mm");

    private Fechas() { }

    public static String formato(long ms) {
        return FORMATO.format(Instant.ofEpochMilli(ms).atZone(LIMA));
    }

    /** Convierte "2026-11-29T17:30" (hora de Lima) a milisegundos. */
    public static long aMs(String texto) {
        try {
            return LocalDateTime.parse(texto.trim()).atZone(LIMA).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            throw new NegocioException("Fecha inválida.");
        }
    }

    public static LocalDate aFecha(long ms) {
        return Instant.ofEpochMilli(ms).atZone(LIMA).toLocalDate();
    }

    public static LocalDate parseFecha(String texto) {
        try {
            return LocalDate.parse(texto.trim());
        } catch (RuntimeException e) {
            throw new NegocioException("Fecha de producción inválida.");
        }
    }

    public static long inicioDia(LocalDate fecha) {
        return fecha.atStartOfDay(LIMA).toInstant().toEpochMilli();
    }
}
