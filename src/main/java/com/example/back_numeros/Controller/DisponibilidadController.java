package com.example.back_numeros.Controller;

import com.example.back_numeros.Repository.DisponibilidadRepository;
import com.example.back_numeros.Config.PaginationRequest;
import com.example.back_numeros.model.Disponibilidad;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/disponibilidades")
public class DisponibilidadController {

    @Autowired
    DisponibilidadRepository disponibilidadRepository;

    @GetMapping("/traer")
    @Transactional(readOnly = true)
    public List<Disponibilidad> traerTodas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PaginationRequest.bounded(page, size);
        return disponibilidadRepository.findAll(pageable).getContent();
    }

    @GetMapping("/usuario/{usuarioId}")
    @Transactional(readOnly = true)
    public List<Disponibilidad> traerPorUsuario(@PathVariable Long usuarioId) {
        return disponibilidadRepository.findByUsuarioId(usuarioId);
    }

    @PostMapping("/agregar")
    public ResponseEntity<?> agregarDisponibilidad(@RequestBody Disponibilidad disponibilidad) {
        if (disponibilidad == null || disponibilidad.getUsuario() == null) {
            return ResponseEntity.badRequest().body("Datos inválidos");
        }
        return ResponseEntity.ok(disponibilidadRepository.save(disponibilidad));
    }

    @DeleteMapping("/borrar/{id}")
    public ResponseEntity<?> borrarDisponibilidad(@PathVariable Long id) {
        if (disponibilidadRepository.existsById(id)) {
            disponibilidadRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
}
