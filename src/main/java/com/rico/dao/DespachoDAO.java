package com.rico.dao;

import com.rico.modelo.DetalleConsumo;
import com.rico.modelo.Despacho;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DespachoDAO implements Dao<Despacho, String> {

    @Override
    public List<Despacho> listar(Connection c) throws SQLException {
        Map<String, List<DetalleConsumo>> detalles = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id_despacho, id_lote, cantidad FROM despacho_detalle ORDER BY id_despacho, id_lote");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                detalles.computeIfAbsent(rs.getString("id_despacho"), k -> new ArrayList<>())
                        .add(new DetalleConsumo(rs.getString("id_lote"), rs.getInt("cantidad")));
            }
        }
        List<Despacho> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, ms, camara, producto, usuario, perfil, cantidad FROM despacho ORDER BY ms DESC, id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Despacho d = new Despacho(rs.getString("id"), rs.getLong("ms"), rs.getString("camara"),
                        rs.getString("producto"), rs.getString("usuario"), rs.getString("perfil"), rs.getInt("cantidad"));
                d.getDetalle().addAll(detalles.getOrDefault(d.getId(), List.of()));
                lista.add(d);
            }
        }
        return lista;
    }

    @Override
    public Optional<Despacho> buscar(Connection c, String id) throws SQLException {
        return listar(c).stream().filter(d -> d.getId().equals(id)).findFirst();
    }

    public void insertar(Connection c, Despacho d) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO despacho (id, ms, camara, producto, usuario, perfil, cantidad) VALUES (?,?,?,?,?,?,?)")) {
            ps.setString(1, d.getId());
            ps.setLong(2, d.getMs());
            ps.setString(3, d.getCamara());
            ps.setString(4, d.getProducto());
            ps.setString(5, d.getUsuario());
            ps.setString(6, d.getPerfil());
            ps.setInt(7, d.getCantidad());
            ps.executeUpdate();
        }
        for (DetalleConsumo x : d.getDetalle()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO despacho_detalle (id_despacho, id_lote, cantidad) VALUES (?,?,?)")) {
                ps.setString(1, d.getId());
                ps.setString(2, x.idLote());
                ps.setInt(3, x.cantidad());
                ps.executeUpdate();
            }
        }
    }
}
