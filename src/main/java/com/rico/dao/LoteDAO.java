package com.rico.dao;

import com.rico.modelo.DetalleConsumo;
import com.rico.modelo.Lote;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LoteDAO implements Dao<Lote, String> {
    private static final String SEL =
            "SELECT id, camara, producto, categoria, bandejas, saldo, ms, fecha_prod, inspeccion, baja, motivo FROM lote";

    @Override
    public List<Lote> listar(Connection c) throws SQLException {
        return consultar(c, SEL + " ORDER BY id");
    }

    /** Busca y bloquea el lote (FOR UPDATE) para modificarlo dentro de la transacción. */
    @Override
    public Optional<Lote> buscar(Connection c, String id) throws SQLException {
        return consultar(c, SEL + " WHERE id = ? FOR UPDATE", id).stream().findFirst();
    }

    public List<Lote> porCamaraYProducto(Connection c, String camara, String producto) throws SQLException {
        return consultar(c, SEL + " WHERE camara = ? AND producto = ? ORDER BY id FOR UPDATE", camara, producto);
    }

    public void insertar(Connection c, Lote l) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO lote (id, camara, producto, categoria, bandejas, saldo, ms, fecha_prod, inspeccion, baja, motivo) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setString(1, l.getId());
            ps.setString(2, l.getCamara());
            ps.setString(3, l.getProducto());
            ps.setString(4, l.getCategoria());
            ps.setInt(5, l.getBandejas());
            ps.setInt(6, l.getSaldo());
            ps.setLong(7, l.getMs());
            ps.setDate(8, Date.valueOf(l.getFechaProd()));
            ps.setString(9, l.getInspeccion());
            ps.setBoolean(10, l.isBaja());
            ps.setString(11, l.getMotivo());
            ps.executeUpdate();
        }
        for (DetalleConsumo o : l.getOrigen()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO lote_origen (id_rebanado, id_granel, cantidad) VALUES (?,?,?)")) {
                ps.setString(1, l.getId());
                ps.setString(2, o.idLote());
                ps.setInt(3, o.cantidad());
                ps.executeUpdate();
            }
        }
    }

    public void actualizar(Connection c, Lote l) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE lote SET producto=?, categoria=?, bandejas=?, saldo=?, ms=?, fecha_prod=?, inspeccion=?, baja=?, motivo=? "
                        + "WHERE id=?")) {
            ps.setString(1, l.getProducto());
            ps.setString(2, l.getCategoria());
            ps.setInt(3, l.getBandejas());
            ps.setInt(4, l.getSaldo());
            ps.setLong(5, l.getMs());
            ps.setDate(6, Date.valueOf(l.getFechaProd()));
            ps.setString(7, l.getInspeccion());
            ps.setBoolean(8, l.isBaja());
            ps.setString(9, l.getMotivo());
            ps.setString(10, l.getId());
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------
    private List<Lote> consultar(Connection c, String sql, Object... params) throws SQLException {
        Map<String, List<DetalleConsumo>> origenes = origenes(c);
        List<Lote> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Lote l = Lote.crear(rs.getString("camara"), rs.getString("id"), rs.getString("producto"),
                            rs.getString("categoria"), rs.getInt("bandejas"), rs.getInt("saldo"), rs.getLong("ms"),
                            rs.getDate("fecha_prod").toLocalDate(), rs.getString("inspeccion"),
                            rs.getBoolean("baja"), rs.getString("motivo"));
                    l.getOrigen().addAll(origenes.getOrDefault(l.getId(), List.of()));
                    lista.add(l);
                }
            }
        }
        return lista;
    }

    private Map<String, List<DetalleConsumo>> origenes(Connection c) throws SQLException {
        Map<String, List<DetalleConsumo>> m = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id_rebanado, id_granel, cantidad FROM lote_origen ORDER BY id_rebanado, id_granel");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                m.computeIfAbsent(rs.getString("id_rebanado"), k -> new ArrayList<>())
                        .add(new DetalleConsumo(rs.getString("id_granel"), rs.getInt("cantidad")));
            }
        }
        return m;
    }
}
