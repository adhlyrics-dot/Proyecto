package com.rico.dao;

import com.rico.modelo.Perfil;
import com.rico.modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioDAO implements Dao<Usuario, String> {
    private static final String SEL = "SELECT usuario, password_hash, nombre, perfil FROM usuario";

    @Override
    public List<Usuario> listar(Connection c) throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SEL); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    @Override
    public Optional<Usuario> buscar(Connection c, String usuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SEL + " WHERE usuario = ?")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(rs.getString("usuario"), rs.getString("nombre"),
                Perfil.desde(rs.getString("perfil")), rs.getString("password_hash"));
    }
}
