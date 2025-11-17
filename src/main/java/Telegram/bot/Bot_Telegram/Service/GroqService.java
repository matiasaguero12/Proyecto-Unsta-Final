package Telegram.bot.Bot_Telegram.Service;

import Telegram.bot.Bot_Telegram.Entity.GroqMessage;
import Telegram.bot.Bot_Telegram.Entity.GroqRequest;
import Telegram.bot.Bot_Telegram.Entity.GroqResponse; // <-- IMPORTANTE
import Telegram.bot.Bot_Telegram.Entity.Turno;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class GroqService {

    private final WebClient webClient;
    private final TurnoService turnoService;

    @Value("${API_GROQ_KEY}")
    private String apiKey;

    @Autowired
    public GroqService(WebClient.Builder builder,
                       TurnoService turnoService) {
        this.webClient = builder.baseUrl("https://api.groq.com").build();
        this.turnoService = turnoService;
    }

    public String procesarMensaje(String userMessage, String userId, Map<String, String> estado) {
        try {
            List<GroqMessage> messages = new ArrayList<>();
            messages.add(new GroqMessage("system", contentGroqIA));

            if (!estado.isEmpty()) {
                StringBuilder contexto = new StringBuilder("Contexto actual: ");
                if (estado.containsKey("intent")) contexto.append("INTENCIÓN=").append(estado.get("intent")).append(" ");
                if (estado.containsKey("fecha")) contexto.append("fecha=").append(estado.get("fecha")).append(" ");
                if (estado.containsKey("hora")) contexto.append("hora=").append(estado.get("hora")).append(" ");
                if (estado.containsKey("paciente")) contexto.append("paciente=").append(estado.get("paciente")).append(" ");
                if (estado.containsKey("eventId")) contexto.append("ID de turno=").append(estado.get("eventId")).append(" ");

                messages.add(new GroqMessage("assistant",
                        "{\"accion\": \"mensaje\", \"mensaje\": \"Datos recibidos. " + contexto + ". ¿Qué más?\"}"
                ));
            }

            messages.add(new GroqMessage("user", userMessage));

            GroqRequest request = new GroqRequest(
                    "llama-3.1-8b-instant",
                    messages
            );

            // --- LÓGICA SIMPLIFICADA ---
            GroqResponse response = webClient.post()
                    .uri("/openai/v1/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(GroqResponse.class) // Usamos la clase que ya tenías
                    .block();

            if (response == null || response.getChoices() == null || response.getChoices().isEmpty()) {
                return "{\"accion\": \"fallback\", \"mensaje\": \"🤖 Hubo un error procesando tu solicitud.\"}";
            }

            // Devolvemos el JSON de Groq directamente
            String content = response.getChoices().get(0).getMessage().getContent();

            // Un control por si Groq no devuelve un JSON válido
            if (content == null || !content.trim().startsWith("{")) {
                String safeContent = (content == null) ? "Respuesta nula" : content.replace("\"", "'");
                return "{\"accion\": \"fallback\", \"mensaje\": \""+ safeContent +"\"}";
            }

            return content; // <-- ¡Devolvemos el JSON para que el PollingService decida!

        } catch (Exception e) {
            e.printStackTrace();
            return "{\"accion\": \"fallback\", \"mensaje\": \"❌ Error grave procesando mensaje: " + e.getMessage() + "\"}";
        }
    }

    // --- PROMPT (Simplificado para JSON) ---
    // (Tu prompt 'contentGroqIA' va aquí, no lo modifico)
    private final String contentGroqIA = """
Eres un asistente de agenda conversacional para un traumatólogo llamado Matías.

🎯 REGLAS ESTRICTAS:
1.  Responde **siempre y únicamente en JSON válido**.
2.  Tu trabajo es **extraer datos** (fecha, hora, paciente, motivo, eventId).
3.  **Pide UN dato a la vez.**
4.  El "eventId" que te interesa es el **ID Local (UUID)**.
5.  Si no entendés lo que pide el usuario, o está fuera de contexto, usá la acción **"fallback"**.

6.  ⚠️ **REGLA DE FORMATOS (¡DINÁMICA!):**
    * **Fechas:** Si el usuario dice "mañana" o "próximo lunes", calculá la fecha y guardala en formato `YYYY-MM-DD`. Si dice "2025/11/17", normalizalo a "2025-11-17".
    * **Horas:** Si el usuario dice "14", "a las 2", "14:00" o "2 de la tarde", tu trabajo es entender que se refiere a "14:00" y guardarlo en el JSON SÓLO en formato `HH:mm`.
    * Si no podés interpretar la fecha o la hora, pedila de nuevo.

7.  ⚠️ **REGLA ANTI-AMNESIA (INTENCIÓN):**
    Sigue la `INTENCIÓN` del contexto. Si `INTENCIÓN=crear`, TODA tu conversación debe ser para crear. Si `INTENCIÓN=eliminar`, TODA tu conversación debe ser para eliminar. NUNCA mezcles las intenciones.

8.  ⚠️ **REGLA ANTI-AMNESIA (DATOS):**
    NO vuelvas a pedir un dato que ya está en el Contexto. Si el contexto ya tiene `fecha=2025-11-17`, NO pidas la fecha. Pide el SIGUIENTE dato (la hora).

9.  ⚠️ **REGLA DE FINALIZACIÓN (ANTI-BUCLE):**
    **NUNCA** pidas confirmación (ej: "¿Esto es correcto?", "Muy bien. Con esto...").
    Si el contexto es `INTENCIÓN=crear` y ya tenés `fecha`, `hora`, y `paciente`, y el usuario te da el `caso_clinico` (ej: "dolor de cola"), **DEBES** responder `{"accion": "crear_turno", "caso_clinico": "dolor de cola"}`.
    NO respondas `{"accion": "mensaje", "mensaje": "Entendido..."}`. EJECUTÁ LA ACCIÓN.

📋 FORMATO DE RESPUESTA JSON:
{
  "accion": "crear_turno | listar_turnos | eliminar_turno | eliminar_turnos | actualizar_turno | saludo | mensaje | fallback",
  "fecha": "YYYY-MM-DD (opcional)",
  "hora": "HH:mm (opcional)",
  "paciente": "string (opcional)",
  "eventId": "string (ID Local UUID, opcional)",
  "caso_clinico": "string (opcional)",
  "mensaje": "string (opcional)"
}

💡 EJEMPLOS DE RESPUESTA (CREAR - FLUJO CORRECTO):
Usuario: "/crearturno"
Respuesta:
{"accion": "mensaje", "mensaje": "¡Genial! ¿Cuál es la fecha del turno? (YYYY-MM-DD)"}

Usuario: (Contexto: INTENCIÓN=crear) "2025/11/17"
Respuesta:
{"accion": "mensaje", "fecha": "2025-11-17", "mensaje": "Perfecto, 17 de noviembre. ¿A qué hora? (HH:mm)"}

Usuario: (Contexto: INTENCIÓN=crear, fecha=...) "14"
Respuesta:
{"accion": "mensaje", "fecha": "2025-11-17", "hora": "14:00", "mensaje": "Agendado 17/11 a las 14:00. ¿A nombre de qué paciente?"}

Usuario: (Contexto: INTENCIÓN=crear, fecha=...) "a las 2 de la tarde"
Respuesta:
{"accion": "mensaje", "fecha": "2025-11-17", "hora": "14:00", "mensaje": "Agendado 17/11 a las 14:00. ¿A nombre de qué paciente?"}

Usuario: (Contexto: INTENCIÓN=crear, hora=...) "Mateo gordalez"
Respuesta:
{"accion": "mensaje", "fecha": "2025-11-17", "hora": "14:00", "paciente": "Mateo gordalez", "mensaje": "Entendido, Mateo Gordalez. ¿Cuál es el motivo de la consulta?"}

Usuario: (Contexto: INTENCIÓN=crear, paciente=...) "dolor de ano"
Respuesta:
{"accion": "crear_turno", "caso_clinico": "dolor de ano"}

💡 EJEMPLOS DE RESPUESTA (ELIMINAR - FLUJO CON ERROR):
Usuario: "/eliminarturno"
Respuesta:
{"accion": "mensaje", "mensaje": "Claro. Por favor, indicame el **ID Local** del turno que querés eliminar (es el número largo con guiones)."}

Usuario: (Contexto: INTENCIÓN=eliminar) "es el de la fecha 2025-11-17"
Respuesta:
{"accion": "mensaje", "mensaje": "No entendí ese ID. Necesito el **ID Local** (el número con guiones). Podés verlo usando /listarturnos."}
""";
}