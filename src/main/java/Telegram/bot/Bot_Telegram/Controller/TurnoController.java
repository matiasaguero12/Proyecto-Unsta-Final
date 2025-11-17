package Telegram.bot.Bot_Telegram.Controller;

import Telegram.bot.Bot_Telegram.Entity.Turno;
import Telegram.bot.Bot_Telegram.Service.TurnoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/turnos") // Ruta base
public class TurnoController {

    private final TurnoService turnoService;

    @Autowired
    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    /**
     * Endpoint para CREAR un turno (POST /api/turnos)
     */
    @PostMapping
    public ResponseEntity<String> crearTurno(
            @RequestBody Turno nuevoTurno,
            @RequestParam String userId) { // Necesitas pasar el userId en la query

        if (userId == null || userId.isBlank()) {
            return ResponseEntity.badRequest().body("❌ El 'userId' es obligatorio para crear un turno.");
        }

        nuevoTurno.setUserId(userId);

        String respuesta = turnoService.crearTurnoCompleto(nuevoTurno, userId);

        if (respuesta.startsWith("❌")) {
            return ResponseEntity.status(500).body(respuesta);
        }
        return ResponseEntity.status(201).body(respuesta); // 201 Created
    }

    /**
     * Endpoint para LEER TODOS los turnos (GET /api/turnos)
     * Lee directamente del archivo JSON.
     */
    @GetMapping
    public ResponseEntity<List<Turno>> getTodosLosTurnos() {
        try {
            List<Turno> turnos = turnoService.getTodosLosTurnos(); // <-- Lee los datos que el bot guarda
            if (turnos.isEmpty()) {
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.ok(turnos);
        } catch (IOException e) {
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Endpoint para LEER UN turno por ID (GET /api/turnos/{id})
     */
    @GetMapping("/{id}")
    public ResponseEntity<Turno> getTurnoPorId(@PathVariable String id) {
        try {
            Optional<Turno> turno = turnoService.getTurnoById(id);
            return turno.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IOException e) {
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Endpoint para ACTUALIZAR un turno (PUT /api/turnos/{id})
     */
    @PutMapping("/{id}")
    public ResponseEntity<String> updateTurno(
            @PathVariable String id,
            @RequestBody Turno turnoActualizado,
            @RequestParam String userId) {

        if (userId == null || userId.isBlank()) {
            return ResponseEntity.badRequest().body("❌ El 'userId' es obligatorio.");
        }

        String respuesta = turnoService.actualizarTurnoCompleto(id, turnoActualizado, userId);

        if (respuesta.startsWith("❌")) {
            if (respuesta.contains("No se encontró")) {
                return ResponseEntity.status(404).body(respuesta);
            }
            return ResponseEntity.status(500).body(respuesta);
        }
        return ResponseEntity.ok(respuesta);
    }

    /**
     * Endpoint para ELIMINAR un turno (DELETE /api/turnos/{id})
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTurnoPorId(
            @PathVariable String id,
            @RequestParam String userId) {

        if (userId == null || userId.isBlank()) {
            return ResponseEntity.badRequest().body("❌ El 'userId' es obligatorio para eliminar.");
        }

        String respuesta = turnoService.eliminarTurnoCompleto(id, userId);

        if (respuesta.startsWith("❌")) {
            if (respuesta.contains("No se encontró")) {
                return ResponseEntity.status(404).body(respuesta);
            }
            return ResponseEntity.status(500).body(respuesta);
        }

        return ResponseEntity.ok(respuesta);
    }
}