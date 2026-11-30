package com.rico.servicio;

import com.rico.dao.UsuarioDAO;
import com.rico.excepcion.NegocioException;
import com.rico.modelo.Usuario;
import com.rico.util.Conexion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Inicio de sesión: valida contra MySQL y entrega un token que se guarda en memoria. */
public class AuthService {
    private final UsuarioDAO usuarioDao = new UsuarioDAO();
    private final Map<String, Usuario> sesiones = new ConcurrentHashMap<>();

    public Map<String, Object> login(String usuario, String clave) {
        String id = usuario == null ? "" : usuario.trim().toLowerCase();
        Usuario u = Conexion.transaccion(c -> usuarioDao.buscar(c, id)
                .filter(x -> x.verificar(clave == null ? "" : clave))
                .orElse(null));
        if (u == null) throw new NegocioException("Usuario o contraseña incorrectos");

        String token = UUID.randomUUID().toString();
        sesiones.put(token, u);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("usuario", u.getUsuario());
        r.put("nombre", u.getNombre());
        r.put("perfil", u.getPerfil().etiqueta());
        r.put("token", token);
        return r;
    }

    public Optional<Usuario> validar(String token) {
        return token == null ? Optional.empty() : Optional.ofNullable(sesiones.get(token));
    }

    public void cerrar(String token) {
        if (token != null) sesiones.remove(token);
    }
}
