package com.example.back_numeros.Repository;

import com.example.back_numeros.DTO.UsuarioResumenDTO;
import com.example.back_numeros.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsuario(String usuario);

    @Query("SELECT new com.example.back_numeros.DTO.UsuarioResumenDTO(u.id, u.usuario, u.nombre, u.apellido) " +
            "FROM Usuario u WHERE u.conductor = true ORDER BY u.apellido ASC, u.nombre ASC")
    List<UsuarioResumenDTO> findConductoresResumen();

    @Query("SELECT new com.example.back_numeros.DTO.UsuarioResumenDTO(u.id, u.usuario, u.nombre, u.apellido) " +
            "FROM Usuario u WHERE u.habilitacionPublica = true ORDER BY u.apellido ASC, u.nombre ASC")
    List<UsuarioResumenDTO> findHabilitadosPublicaResumen();
}