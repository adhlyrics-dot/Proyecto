package com.rico.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrato genérico de acceso a datos: T = entidad, ID = tipo de su clave. */
public interface Dao<T, ID> {
    List<T> listar(Connection c) throws SQLException;

    Optional<T> buscar(Connection c, ID id) throws SQLException;
}
