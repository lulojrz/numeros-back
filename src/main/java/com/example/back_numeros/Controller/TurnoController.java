package com.example.back_numeros.Controller;


import com.example.back_numeros.Repository.PlantillaTurnoRepository;
import com.example.back_numeros.Repository.PuntoPredicacionRepository;
import com.example.back_numeros.Repository.TurnoRepository;
import com.example.back_numeros.Repository.UsuarioRepository;
import com.example.back_numeros.Config.PaginationRequest;
import com.example.back_numeros.model.PlantillaTurno;
import com.example.back_numeros.model.PuntoPredicacion;
import com.example.back_numeros.model.Turno;
import com.example.back_numeros.model.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/turnos")

public class TurnoController {

    @Autowired
    private TurnoRepository turnoRepository;

    @Autowired
    private PlantillaTurnoRepository plantillaTurnoRepository;
    @Autowired
    private PuntoPredicacionRepository puntoPredicacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository; // Tu repo de usuarios existente
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping("/puntos")
    @Transactional(readOnly = true)
    public List<PuntoPredicacion> obtenerPuntos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PaginationRequest.bounded(page, size);
        return puntoPredicacionRepository.findAll(pageable).getContent();
    }
    @PostMapping("/puntos")
    public PuntoPredicacion agregarPunto(@RequestBody PuntoPredicacion puntoPredicacion){
        puntoPredicacionRepository.save(puntoPredicacion);
        messagingTemplate.convertAndSend("/topic/turnos", "Actualizacion");
        return puntoPredicacion;

    }

    @PutMapping("/puntos/{id}")
    public PuntoPredicacion editarPunto(@PathVariable Long id, @RequestBody PuntoPredicacion puntoPredicacion_a_editar) {
        Optional<PuntoPredicacion> puntoPredicacion1 = puntoPredicacionRepository.findById(id);

        return puntoPredicacion1.map(puntoPredicacion2 -> {

            puntoPredicacion2.setActivo(puntoPredicacion_a_editar.isActivo());

            PuntoPredicacion guardado = puntoPredicacionRepository.save(puntoPredicacion2);
            messagingTemplate.convertAndSend("/topic/turnos", "Actualizacion");
            return guardado;
        }).orElseThrow(() -> new RuntimeException("No se encontró el punto con ID: " + id));
    }




    @PostMapping("/crear")
    public PlantillaTurno crearTurno(@RequestBody PlantillaTurno plantillaTurno){
        plantillaTurnoRepository.save(plantillaTurno);
        return plantillaTurno;
    }

    @GetMapping("/obtener")
    @Transactional(readOnly = true)
    public List<PlantillaTurno> obtenerTurnos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PaginationRequest.bounded(page, size);
        return plantillaTurnoRepository.findAll(pageable).getContent();
    }
    @DeleteMapping("/eliminar/{id}")
    public ResponseEntity<String> borrarTurno(@PathVariable Long id) {
        if (!plantillaTurnoRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        plantillaTurnoRepository.deleteById(id);
        messagingTemplate.convertAndSend("/topic/turnos", "Actualizacion");
        return ResponseEntity.ok("Horario de plantilla eliminado correctamente.");
    }


    // 1. TRAER TURNOS DE UNA SEMANA
    @GetMapping("/semana")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Turno>> obtenerTurnosSemana(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {

        // Calculamos el lunes y el domingo de la semana de la fecha recibida
        LocalDate lunes = fecha.with(DayOfWeek.MONDAY);
        LocalDate domingo = fecha.with(DayOfWeek.SUNDAY);

        List<Turno> turnos = turnoRepository.findByFechaBetweenOrderByFechaAscHoraInicioAsc(lunes, domingo);
        return ResponseEntity.ok(turnos);
    }

    // 2. GENERAR TURNOS SEMANALES DESDE LA PLANTILLA (Solo Admin)
    @PostMapping("/generar")
    public ResponseEntity<String> generarTurnosSemana(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lunes) {

        if (lunes.getDayOfWeek() != DayOfWeek.MONDAY) {
            return ResponseEntity.badRequest().body("La fecha enviada debe ser un Lunes.");
        }

        List<PlantillaTurno> plantillas = new ArrayList<>();
        int page = 0;
        Page<PlantillaTurno> plantillaPage;
        do {
            plantillaPage = plantillaTurnoRepository.findAll(Pageable.ofSize(100).withPage(page++));
            plantillas.addAll(plantillaPage.getContent());
        } while (plantillaPage.hasNext());
        if (plantillas.isEmpty()) {
            return ResponseEntity.badRequest().body("No hay horarios configurados en la plantilla.");
        }

        // Evitar generar duplicados para la misma semana
        LocalDate domingo = lunes.plusDays(6);
        List<Turno> existentes = turnoRepository.findByFechaBetweenOrderByFechaAscHoraInicioAsc(lunes, domingo);
        if (!existentes.isEmpty()) {
            return ResponseEntity.badRequest().body("Ya existen turnos generados para esta semana.");
        }

        // Generamos los turnos de la semana usando el molde de la plantilla
        for (PlantillaTurno plantilla : plantillas) {
            int diasSumar = plantilla.getDiaSemana().getValue() - DayOfWeek.MONDAY.getValue();
            LocalDate fechaTurno = lunes.plusDays(diasSumar);

            Turno nuevoTurno = new Turno();
            nuevoTurno.setFecha(fechaTurno);
            nuevoTurno.setHoraInicio(plantilla.getHoraInicio());
            nuevoTurno.setHoraFin(plantilla.getHoraFin());
            nuevoTurno.setPunto(plantilla.getPunto());
            // ¡ESTA ES LA MAGIA!: Si el molde tiene hermanos fijos, los copia al turno de la semana
            nuevoTurno.setPublicador1(plantilla.getPublicador1());
            nuevoTurno.setPublicador2(plantilla.getPublicador2());

            turnoRepository.save(nuevoTurno);
        }

        messagingTemplate.convertAndSend("/topic/turnos", "Actualizacion");
        return ResponseEntity.ok("Se generaron con éxito los turnos para la semana del " + lunes);
    }

    // 3. ANOTARSE / DESANOTARSE EN UN TURNO
    @PutMapping("/anotarse/{id}")
    public ResponseEntity<?> anotarseEnTurno(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Turno> turnoOpt = turnoRepository.findById(id);
        if (turnoOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsuario(authentication.getName());
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("El usuario especificado no existe.");
        }

        Turno turno = turnoOpt.get();
        Usuario user = usuarioOpt.get();

        // LÓGICA DE ASIGNACIÓN:
        // Si el usuario ya está anotado como publicador 1, lo removemos (desanotarse)
        if (turno.getPublicador1() != null && turno.getPublicador1().getId().equals(user.getId())) {
            turno.setPublicador1(null);
        }
        // Si ya está anotado como publicador 2, lo removemos
        else if (turno.getPublicador2() != null && turno.getPublicador2().getId().equals(user.getId())) {
            turno.setPublicador2(null);
        }
        // Si el puesto 1 está libre, se anota ahí
        else if (turno.getPublicador1() == null) {
            turno.setPublicador1(user);
        }
        // Si el puesto 1 está ocupado pero el 2 está libre, se anota de compañero
        else if (turno.getPublicador2() == null) {
            turno.setPublicador2(user);
        }
        // Si ambos puestos están ocupados por otros hermanos
        else {
            return ResponseEntity.badRequest().body("Este turno ya está completo.");
        }

        Turno actualizado = turnoRepository.save(turno);
        messagingTemplate.convertAndSend("/topic/turnos", "Actualizacion");
        return ResponseEntity.ok(actualizado);
    }


    // TRAER TURNOS POR USUARIO
    @GetMapping("/usuario/{usuario}")
    @Transactional(readOnly = true)
    public List<Turno> encontrarTurnos(
            @PathVariable String usuario,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        // Le pasamos 'usuario' dos veces: una para publicador1 y otra para publicador2
        Pageable pageable = PaginationRequest.bounded(page, size);
        return turnoRepository.findByPublicador1_UsuarioOrPublicador2_Usuario(usuario, usuario, pageable)
                .getContent();
    }
    //TRAER TODOS LOS TURNOS
    @GetMapping("/todos")
    @Transactional(readOnly = true)
    public ResponseEntity<?> traerTurnosPorAno(
            @RequestParam(required = false) String year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PaginationRequest.bounded(page, size);
        if (year != null && !year.isEmpty()) {
            final int y;
            try {
                y = Integer.parseInt(year);
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("El año debe ser numérico.");
            }
            LocalDate inicio = LocalDate.of(y - 1, 9, 1);
            LocalDate fin = LocalDate.of(y, 8, 31);
            return ResponseEntity.ok(turnoRepository
                    .findByFechaBetweenOrderByFechaAscHoraInicioAsc(inicio, fin, pageable).getContent());
        }
        return ResponseEntity.ok(turnoRepository.findAll(pageable).getContent());
    }
}