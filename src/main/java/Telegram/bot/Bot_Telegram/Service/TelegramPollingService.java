package Telegram.bot.Bot_Telegram.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import Telegram.bot.Bot_Telegram.Entity.Turno;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.Map;

@Service
public class TelegramPollingService extends TelegramLongPollingBot {

    @Autowired private GroqService groqService;
    @Autowired private TurnoService turnoService;
    @Autowired private ConversacionService conversacionService;

    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${BOT_USERNAME}")
    private String botUsername;
    @Value("${BOT_TOKEN}")
    private String botToken;

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    private void enviar(BotApiMethod<?> method) {
        try {
            if (method != null) {
                execute(method);
            }
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (update == null) return;
            var message = update.getMessage();
            if (message == null || message.getText() == null) return;

            String chatId = message.getChatId().toString();
            String text = message.getText().trim();

            Map<String, String> estado = conversacionService.getState(chatId);

            // Comandos directos
            if (text.equalsIgnoreCase("/start")) {
                conversacionService.clearState(chatId);
                mostrarMenu(chatId);
                return;
            }

            // Saludo
            if (text.equalsIgnoreCase("hola") || text.equalsIgnoreCase("buenas") || text.equalsIgnoreCase("saludos")) {
                mostrarMenu(chatId);
                return;
            }

            if (text.equalsIgnoreCase("/crearturno") || text.equalsIgnoreCase("/turno")) {
                estado.clear();
                estado.put("intent", "crear");
                conversacionService.saveState(chatId, estado);
                enviar(buildSend(chatId, "📅 Vamos a crear un turno. ¿Cuál es la fecha? (YYYY-MM-DD)"));
                return;
            }
            if (text.equalsIgnoreCase("/listarturnos") || text.equalsIgnoreCase("/misturnos")) {
                String resp = turnoService.listarTurnos(chatId);
                enviar(buildSend(chatId, resp));
                return;
            }
            if (text.equalsIgnoreCase("/eliminarturno")) {
                estado.clear();
                estado.put("intent", "eliminar");
                conversacionService.saveState(chatId, estado);
                enviar(buildSend(chatId, "🗑️ Indica el ID local del turno que querés eliminar:"));
                return;
            }
            if (text.equalsIgnoreCase("/cancelar")) {
                conversacionService.clearState(chatId);
                enviar(buildSend(chatId, "✅ Proceso cancelado."));
                return;
            }

            // Proceso de creación de turno
            if (estado.containsKey("intent") && estado.get("intent").equals("crear")) {
                if (!estado.containsKey("fecha")) {
                    estado.put("fecha", text);
                    enviar(buildSend(chatId, "Perfecto, " + text + ". ¿A qué hora? (HH:mm)"));
                    conversacionService.saveState(chatId, estado);
                    return;
                }
                if (!estado.containsKey("hora")) {
                    estado.put("hora", text);
                    enviar(buildSend(chatId, "Agendado " + estado.get("fecha") + " a las " + text + ". ¿A nombre de qué paciente?"));
                    conversacionService.saveState(chatId, estado);
                    return;
                }
                if (!estado.containsKey("paciente")) {
                    estado.put("paciente", text);
                    enviar(buildSend(chatId, "Paciente confirmado: " + text + ". ¿Cuál es el motivo de la consulta?"));
                    conversacionService.saveState(chatId, estado);
                    return;
                }
                if (!estado.containsKey("caso_clinico")) {
                    estado.put("caso_clinico", text);

                    // Al haber completado todos los datos, ahora creamos el turno
                    Turno turno = new Turno();
                    turno.setFecha(estado.get("fecha"));
                    turno.setHora(estado.get("hora"));
                    turno.setPaciente(estado.get("paciente"));
                    turno.setDescripcion(estado.get("caso_clinico"));
                    turno.setTitulo("Consulta traumatología");

                    String respuestaFinal = turnoService.crearTurnoCompleto(turno, chatId);
                    conversacionService.clearState(chatId); // Limpiar estado tras la creación
                    enviar(buildSend(chatId, respuestaFinal));
                    return;
                }
            }

            // Aquí puedes manejar la respuesta de Groq si es necesario
            String respuestaDeGroq = groqService.procesarMensaje(text, chatId, estado);
            enviar(buildSend(chatId, respuestaDeGroq));

        } catch (Exception e) {
            e.printStackTrace();
            if (update != null && update.getMessage() != null) {
                enviar(buildSendSimple(update.getMessage().getChatId().toString(), "❌ Error interno: " + e.getMessage()));
            }
        }
    }

    private void mostrarMenu(String chatId) {
        String welcomeMessage = "👋 ¡Hola! Soy el asistente de turnos del Dr. Matías.\n\n" +
                "📅 /crearturno - Crear turno\n" +
                "📄 /listarturnos - Ver turnos\n" +
                "❌ /eliminarturno - Eliminar turno\n" +
                "✏️ /actualizarturno - Modificar turno";
        enviar(buildSend(chatId, welcomeMessage));
    }

    private SendMessage buildSend(String chatId, String text) {
        return SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .parseMode("Markdown")
                .build();
    }

    private SendMessage buildSendSimple(String chatId, String text) {
        SendMessage m = new SendMessage();
        m.setChatId(chatId);
        m.setText(text);
        return m;
    }
}
