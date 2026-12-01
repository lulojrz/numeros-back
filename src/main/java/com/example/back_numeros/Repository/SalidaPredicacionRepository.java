package com.example.back_numeros.Repository;

import com.example.back_numeros.model.SalidaPredicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SalidaPredicacionRepository extends JpaRepository<SalidaPredicacion, Long> {

    @Query("SELECT s FROM SalidaPredicacion s " +
            "LEFT JOIN FETCH s.conductor " +
            "LEFT JOIN FETCH s.territorio " +
            "LEFT JOIN FETCH s.territorio2 " +
            "LEFT JOIN FETCH s.territorio3 " +
            "WHERE s.fecha BETWEEN :desde AND :hasta " +
            "ORDER BY s.fecha ASC, s.hora ASC")
    List<SalidaPredicacion> findByFechaBetween(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
