package com.example.back_numeros.Repository;

import com.example.back_numeros.model.Turno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    @EntityGraph(attributePaths = {"punto", "publicador1", "publicador2"})
    List<Turno> findByFechaBetweenOrderByFechaAscHoraInicioAsc(LocalDate inicio, LocalDate fin);

    @EntityGraph(attributePaths = {"punto", "publicador1", "publicador2"})
    Page<Turno> findByFechaBetweenOrderByFechaAscHoraInicioAsc(LocalDate inicio, LocalDate fin, Pageable pageable);

    @EntityGraph(attributePaths = {"punto", "publicador1", "publicador2"})
    Page<Turno> findByPublicador1_UsuarioOrPublicador2_Usuario(String usuario1, String usuario2, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"punto", "publicador1", "publicador2"})
    Page<Turno> findAll(Pageable pageable);

    boolean existsByFechaBetween(LocalDate lunes, LocalDate domingo);
}