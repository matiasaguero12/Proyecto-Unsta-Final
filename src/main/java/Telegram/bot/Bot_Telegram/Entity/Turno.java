package Telegram.bot.Bot_Telegram.Entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor // Ahora crea el constructor de 8 argumentos
public class Turno {

    private String id; // UUID Local
    private String fecha;
    private String hora;
    private String titulo;
    private String paciente;
    private String descripcion;
    private String googleEventId; // Este campo ahora no se usa, pero no molesta

    // --- ¡CAMPO NUEVO Y VITAL! ---
    // Para saber de quién es el turno
    private String userId;
}