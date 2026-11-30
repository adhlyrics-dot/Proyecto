package com.rico.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Conexión JDBC a MySQL. Configurable con variables de entorno DB_URL, DB_USER y DB_PASS. */
public final class Conexion {
    private static final String URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/trazabilidad_rico?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USUARIO = env("DB_USER", "root");
    private static final String CLAVE = env("DB_PASS", "");

    private Conexion() { }

    private static String env(String clave, String defecto) {
        String v = System.getenv(clave);
        return (v == null || v.isBlank()) ? defecto : v;
    }

    /** Operación que se ejecuta dentro de una transacción. */
    @FunctionalInterface
    public interface Operacion<T> {
        T ejecutar(Connection c) throws Exception;
    }

    /** Ejecuta la operación en una transacción: confirma si todo sale bien, revierte si hay error. */
    public static <T> T transaccion(Operacion<T> operacion) {
        try (Connection c = DriverManager.getConnection(URL, USUARIO, CLAVE)) {
            c.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar(c);
                c.commit();
                return resultado;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof RuntimeException re) throw re;
                throw new RuntimeException("Error de base de datos: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("No se pudo conectar a MySQL: " + e.getMessage(), e);
        }
    }
}
