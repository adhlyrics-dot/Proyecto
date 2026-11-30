package com.rico.dao;

import com.rico.modelo.Movimiento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MovimientoDAO implements Dao<Movimiento, Long> {
    private static final String SEL = "SELECT id, ms, usuario, perfil, accion, detalle FROM movimiento";

    @Override
    public List<Movimiento> listar(Connection c) throws SQLException {
        List<Movimiento> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SEL + " ORDER BY id DESC"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    @Override
    public Optional<Movimiento> buscar(Connection c, Long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SEL + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    public void insertar(Connection c, Movimiento m) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO movimiento (ms, usuario, perfil, accion, detalle) VALUES (?,?,?,?,?)")) {
            ps.setLong(1, m.getMs());
            ps.setString(2, m.getUsuario());
            ps.setString(3, m.getPerfil());
            ps.setString(4, m.getAccion());
            ps.setString(5, m.getDetalle().length() > 400 ? m.getDetalle().substring(0, 400) : m.getDetalle());
            ps.executeUpdate();
        }
    }

    private Movimiento mapear(ResultSet rs) throws SQLException {
        return new Movimiento(rs.getLong("id"), rs.getLong("ms"), rs.getString("usuario"),
                rs.getString("perfil"), rs.getString("accion"), rs.getString("detalle"));
    }
}
