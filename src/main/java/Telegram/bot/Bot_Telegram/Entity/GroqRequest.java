package Telegram.bot.Bot_Telegram.Entity;

import java.util.List;

public class GroqRequest {
    private String model;
    private List<GroqMessage> messages;

    public GroqRequest(String model, List<GroqMessage> messages) {
        this.model = model;
        this.messages = messages;
    }

    public String getModel() {
        return model;
    }

    public List<GroqMessage> getMessages() {
        return messages;
    }
}
