package com.rico.dao;

import com.rico.modelo.Configuracion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/** Configuración del sistema y secuencias para generar los IDs (G-0001, R-0001, D-0001). */
public class ConfigDAO {

    public Configuracion leer(Connection c) throws SQLException {
        Map<String, Integer> v = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT clave, valor FROM configuracion");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) v.put(rs.getString("clave"), rs.getInt("valor"));
        }
        return new Configuracion(v.getOrDefault("dias_Graneles", 7), v.getOrDefault("dias_Rebanados", 1),
                v.getOrDefault("margen", 12));
    }

    public void guardar(Connection c, String camara, int dias, int margen) throws SQLException {
        upsert(c, "dias_" + camara, dias);
        upsert(c, "margen", margen);
    }

    private void upsert(Connection c, String clave, int valor) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO configuracion (clave, valor) VALUES (?, ?) ON DUPLICATE KEY UPDATE valor = VALUES(valor)")) {
            ps.setString(1, clave);
            ps.setInt(2, valor);
            ps.executeUpdate();
        }
    }

    /** Devuelve el siguiente número de la secuencia (G, R o D) y lo incrementa, bloqueando la fila. */
    public int siguiente(Connection c, String nombre) throws SQLException {
        int actual;
        try (PreparedStatement ps = c.prepareStatement("SELECT valor FROM secuencia WHERE nombre = ? FOR UPDATE")) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Secuencia inexistente: " + nombre);
                actual = rs.getInt(1);
            }
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE secuencia SET valor = valor + 1 WHERE nombre = ?")) {
            ps.setString(1, nombre);
            ps.executeUpdate();
        }
        return actual;
    }
}
