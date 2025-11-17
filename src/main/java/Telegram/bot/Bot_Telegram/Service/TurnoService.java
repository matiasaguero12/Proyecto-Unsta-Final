package Telegram.bot.Bot_Telegram.Service;

import Telegram.bot.Bot_Telegram.Entity.Turno;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TurnoService {

    private final TurnoFileService turnoFileService;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");


    @Autowired
    public TurnoService(TurnoFileService turnoFileService) {
        this.turnoFileService = turnoFileService;
    }

    /**
     * Orquestación de CREAR: Validaciones y guardado en JSON.
     */
    public String crearTurnoCompleto(Turno turno, String userId) {
        try {
            // (Validaciones 1 a 4 se mantienen)
            if (turno.getFecha() == null || turno.getHora() == null || turno.getPaciente() == null) {
                return "❌ Faltan datos (fecha, hora o paciente).";
            }
            LocalDate localDate;
            try {
                localDate = LocalDate.parse(turno.getFecha(), DATE_FORMATTER);
            } catch (Exception e) {
                return "❌ El formato de fecha debe ser YYYY-MM-DD.";
            }
            DayOfWeek dia = localDate.getDayOfWeek();
            if (!(dia == DayOfWeek.MONDAY || dia == DayOfWeek.WEDNESDAY || dia == DayOfWeek.FRIDAY)) {
                return "❌ Solo se pueden crear turnos los días Lunes, Miércoles o Viernes.";
            }
            if (localDate.isBefore(LocalDate.now())) {
                return "❌ No se puede crear un turno en el pasado.";
            }

            // 5. Validar disponibilidad
            List<Turno> turnosExistentes = turnoFileService.leerTurnos();
            boolean ocupado = turnosExistentes.stream()
                    .anyMatch(t -> t.getFecha().equals(turno.getFecha()) && t.getHora().equals(turno.getHora()));

            if (ocupado) {
                return "❌ ¡Horario ocupado! Ya existe un turno para el " + turno.getFecha() + " a las " + turno.getHora() + ".";
            }

            turnoFileService.guardarTurno(turno);

            return "✅ **¡Turno creado con éxito!**\n\n" +
                    "📅 Fecha: " + turno.getFecha() + "\n" +
                    "⏰ Hora: " + turno.getHora() + "\n" +
                    "👤 Paciente: " + turno.getPaciente() + "\n" +
                    "📝 Motivo: " + turno.getDescripcion() + "\n\n" +
                    "ℹ️ **ID del Turno:** `" + turno.getId() + "`" + // Se mantiene el formato aquí para que sea fácil copiarlo
                    "\n(Guardá este ID si necesitás modificar o eliminar el turno)";

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Error grave al crear el turno: " + e.getMessage();
        }
    }

    /**
     * Orquestación de LISTAR: Lee del JSON, filtra por usuario y formatea.
     */
    public String listarTurnos(String userId) {
        try {
            List<Turno> turnos = turnoFileService.leerTurnos();

            List<Turno> turnosDelUsuario = turnos.stream()
                    .filter(t -> t.getUserId() != null && t.getUserId().equals(userId))
                    .sorted((t1, t2) -> (t1.getFecha() + t1.getHora()).compareTo(t2.getFecha() + t2.getHora()))
                    .collect(Collectors.toList());

            if (turnosDelUsuario.isEmpty()) {
                return "📭 No tenés turnos próximos.";
            }

            // --- TEXTO ACTUALIZADO ---
            StringBuilder sb = new StringBuilder("📅 Tus turnos próximos:\n");
            sb.append("(Para modificar o eliminar, usá el ID Local)\n");

            for (Turno t : turnosDelUsuario) {
                sb.append("------------------------\n");
                sb.append("🔹 ").append(t.getTitulo()).append(" - ").append(t.getPaciente()).append("\n");
                sb.append("   Fecha: ").append(t.getFecha()).append("\n");
                sb.append("   Hora: ").append(t.getHora()).append("\n");
                sb.append("   Motivo: ").append(t.getDescripcion()).append("\n");
                // --- FORMATO DE ID CAMBIADO ---
                sb.append("   ID Local: ").append(t.getId()).append("\n");
            }
            return sb.toString();
            // --- FIN DEL CAMBIO ---

        } catch (IOException e) {
            e.printStackTrace();
            return "❌ Error al listar los turnos: " + e.getMessage();
        }
    }

    /**
     * Orquestación de ELIMINAR: Valida propiedad y borra de JSON.
     */
    public String eliminarTurnoCompleto(String localId, String userId) {
        try {
            Optional<Turno> turnoOpt = turnoFileService.buscarPorId(localId);
            if (turnoOpt.isEmpty()) {
                return "❌ No se encontró un turno con el ID local: " + localId;
            }

            Turno turno = turnoOpt.get();
            if (!turno.getUserId().equals(userId)) {
                return "❌ No tenés permiso para borrar este turno.";
            }

            boolean eliminado = turnoFileService.eliminarTurno(localId);
            return eliminado ? "✅ Turno eliminado correctamente." : "❌ No se pudo eliminar el turno.";

        } catch (IOException e) {
            e.printStackTrace();
            return "❌ Error al eliminar el turno: " + e.getMessage();
        }
    }

    /**
     * Orquestación de ACTUALIZAR: Valida propiedad y actualiza JSON.
     */
    public String actualizarTurnoCompleto(String localId, Turno turnoActualizado, String userId) {
        try {
            Optional<Turno> turnoOpt = turnoFileService.buscarPorId(localId);
            if (turnoOpt.isEmpty()) {
                return "❌ No se encontró un turno con el ID local: " + localId;
            }

            if (!turnoOpt.get().getUserId().equals(userId)) {
                return "❌ No tenés permiso para actualizar este turno.";
            }

            boolean actualizado = turnoFileService.actualizarTurno(localId, turnoActualizado);
            return actualizado ? "✅ Turno actualizado." : "❌ No se pudo actualizar el turno.";

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Error al actualizar el turno: " + e.getMessage();
        }
    }

    /**
     * Orquestación de ELIMINAR TODOS: Borra todos los turnos de un usuario.
     */
    public String eliminarTodosLosTurnos(String userId) {
        try {
            int borrados = turnoFileService.eliminarTodosLosTurnosPorUserId(userId);
            if (borrados == 0) {
                return "ℹ️ No tenías turnos para eliminar.";
            }
            return "🗑️ Se eliminaron " + borrados + " turnos correctamente.";
        } catch (IOException e) {
            e.printStackTrace();
            return "❌ Error eliminando tus turnos: " + e.getMessage();
        }
    }

    // Métodos de API (GET /api/turnos)
    public List<Turno> getTodosLosTurnos() throws IOException {
        return turnoFileService.leerTurnos();
    }
    public Optional<Turno> getTurnoById(String localId) throws IOException {
        return turnoFileService.buscarPorId(localId);
    }
}