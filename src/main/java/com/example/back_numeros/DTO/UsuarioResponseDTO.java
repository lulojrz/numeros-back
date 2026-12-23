package com.example.back_numeros.DTO;

import com.example.back_numeros.model.Usuario;

public record UsuarioResponseDTO(
        Long id,
        String usuario,
        String nombre,
        String apellido,
        String privilegio,
        Boolean banner,
        String asignacion,
        Boolean carrito,
        String telefono,
        Boolean habilitacionPublica,
        String grupo,
        Boolean conductor,
        String token // null cuando no aplica (ej. /me, listado)
) {
    public static UsuarioResponseDTO from(Usuario u) {
        return from(u, null);
    }

    public static UsuarioResponseDTO from(Usuario u, String token) {
        return new UsuarioResponseDTO(
                u.getId(),
                u.getUsuario(),
                u.getNombre(),
                u.getApellido(),
                u.getPrivilegio(),
                u.getBanner(),
                u.getAsignacion(),
                u.getCarrito(),
                u.getTelefono(),
                u.getHabilitacionPublica(),
                u.getGrupo(),
                u.getConductor(),
                token
        );
    }
}