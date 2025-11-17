package Telegram.bot.Bot_Telegram.Entity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GroqChoice {
    private GroqMessage message;

    public GroqChoice() {}

    public GroqMessage getMessage() {
        return message;
    }

    public void setMessage(GroqMessage message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return "Choice{" +
                "message=" + message +
                '}';
    }
}

