package com.rico.modelo;

import com.rico.util.Datos;

/** Usuario del sistema. La contraseña nunca sale de esta clase (encapsulación). */
public class Usuario {
    private final String usuario;
    private final String nombre;
    private final Perfil perfil;
    private final String hashClave;

    public Usuario(String usuario, String nombre, Perfil perfil, String hashClave) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.perfil = perfil;
        this.hashClave = hashClave;
    }

    public boolean verificar(String claveEnTexto) {
        return hashClave.equalsIgnoreCase(Datos.sha256(claveEnTexto));
    }

    public String getUsuario() { return usuario; }
    public String getNombre() { return nombre; }
    public Perfil getPerfil() { return perfil; }
}
