package com.example.back_numeros.DTO;

import com.example.back_numeros.model.PuntoPredicacion;
import com.example.back_numeros.model.Turno;

import java.time.LocalDate;
import java.time.LocalTime;

public record TurnoDTO(
        Long id,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        PuntoPredicacion punto,
        UsuarioResumenDTO publicador1,
        UsuarioResumenDTO publicador2
) {
    public static TurnoDTO from(Turno t) {
        return new TurnoDTO(
                t.getId(),
                t.getFecha(),
                t.getHoraInicio(),
                t.getHoraFin(),
                t.getPunto(),
                t.getPublicador1() != null
                        ? new UsuarioResumenDTO(
                        t.getPublicador1().getId(),
                        t.getPublicador1().getUsuario(),
                        t.getPublicador1().getNombre(),
                        t.getPublicador1().getApellido())
                        : null,
                t.getPublicador2() != null
                        ? new UsuarioResumenDTO(
                        t.getPublicador2().getId(),
                        t.getPublicador2().getUsuario(),
                        t.getPublicador2().getNombre(),
                        t.getPublicador2().getApellido())
                        : null
        );
    }
}