package com.rico.dao;

import com.rico.modelo.Producto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductoDAO implements Dao<Producto, String> {
    private static final String SEL = "SELECT codigo, nombre, categoria FROM producto";

    @Override
    public List<Producto> listar(Connection c) throws SQLException {
        List<Producto> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SEL + " ORDER BY nombre"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    @Override
    public Optional<Producto> buscar(Connection c, String codigo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SEL + " WHERE codigo = ?")) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    private Producto mapear(ResultSet rs) throws SQLException {
        return new Producto(rs.getString("codigo"), rs.getString("nombre"), rs.getString("categoria"));
    }
}
