package Telegram.bot.Bot_Telegram.Service;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class ConversacionService {
    private final Map<String, Map<String, String>> states = new HashMap<>();

    public Map<String, String> getState(String chatId) {
        return states.computeIfAbsent(chatId, k -> new HashMap<>());
    }

    public void saveState(String chatId, Map<String, String> state) {
        states.put(chatId, state);
    }

    public void clearState(String chatId) {
        states.remove(chatId);
    }
}
