package Telegram.bot.Bot_Telegram.Entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GroqResponse {
    private List<GroqChoice> choices;
    private String error;

    public GroqResponse() {}

    public GroqResponse(String error) {
        this.error = error;
    }

    public List<GroqChoice> getChoices() {
        return choices;
    }

    public void setChoices(List<GroqChoice> choices) {
        this.choices = choices;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    @Override
    public String toString() {
        return "GroqResponse{" +
                "choices=" + choices +
                ", error='" + error + '\'' +
                '}';
    }
}

