package Telegram.bot.Bot_Telegram.Service;

import Telegram.bot.Bot_Telegram.Entity.Turno;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TurnoFileService {

    private final ObjectMapper mapper = new ObjectMapper();
    private final File file = new File("data/turnos.json");

    public TurnoFileService() {
        try {
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                file.createNewFile();
                escribirTurnos(new ArrayList<>()); // Escribe una lista vacía
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // --- MÉTODOS DE LECTURA ---

    public synchronized List<Turno> leerTurnos() throws IOException {
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }
        return mapper.readValue(file, new TypeReference<List<Turno>>() {});
    }

    public synchronized Optional<Turno> buscarPorId(String id) throws IOException {
        return leerTurnos().stream()
                .filter(turno -> turno.getId() != null && turno.getId().equals(id))
                .findFirst();
    }

    // --- MÉTODOS DE ESCRITURA ---

    /**
     * Método helper privado para escribir la lista completa (más seguro)
     */
    private synchronized void escribirTurnos(List<Turno> turnos) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, turnos);
    }

    public synchronized void guardarTurno(Turno nuevoTurno) throws IOException {
        List<Turno> turnos = leerTurnos();
        turnos.add(nuevoTurno);
        escribirTurnos(turnos);
    }

    public synchronized boolean eliminarTurno(String id) throws IOException {
        List<Turno> turnos = leerTurnos();
        List<Turno> turnosActualizados = turnos.stream()
                .filter(turno -> turno.getId() != null && !turno.getId().equals(id))
                .collect(Collectors.toList());

        if (turnos.size() > turnosActualizados.size()) {
            escribirTurnos(turnosActualizados);
            return true;
        }
        return false;
    }

    public synchronized boolean actualizarTurno(String localId, Turno turnoActualizado) throws IOException {
        List<Turno> turnos = leerTurnos();
        boolean encontrado = false;
        List<Turno> turnosActualizados = new ArrayList<>();

        for (Turno turno : turnos) {
            if (turno.getId() != null && turno.getId().equals(localId)) {
                // Actualiza solo los campos que vinieron
                if (turnoActualizado.getFecha() != null) turno.setFecha(turnoActualizado.getFecha());
                if (turnoActualizado.getHora() != null) turno.setHora(turnoActualizado.getHora());
                if (turnoActualizado.getDescripcion() != null) turno.setDescripcion(turnoActualizado.getDescripcion());
                // (No permitimos cambiar paciente o ID)

                turnosActualizados.add(turno);
                encontrado = true;
            } else {
                turnosActualizados.add(turno);
            }
        }

        if (encontrado) {
            escribirTurnos(turnosActualizados);
            return true;
        }
        return false;
    }

    // --- ¡NUEVO MÉTODO! ---
    /**
     * Elimina todos los turnos que coincidan con un userId.
     */
    public synchronized int eliminarTodosLosTurnosPorUserId(String userId) throws IOException {
        List<Turno> turnos = leerTurnos();
        List<Turno> turnosActualizados = turnos.stream()
                .filter(turno -> turno.getUserId() != null && !turno.getUserId().equals(userId))
                .collect(Collectors.toList());

        int turnosEliminados = turnos.size() - turnosActualizados.size();

        if (turnosEliminados > 0) {
            escribirTurnos(turnosActualizados);
        }
        return turnosEliminados; // Devuelve cuántos se borraron
    }
}
