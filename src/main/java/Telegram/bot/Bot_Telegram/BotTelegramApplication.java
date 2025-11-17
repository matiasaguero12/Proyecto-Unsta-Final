package Telegram.bot.Bot_Telegram;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BotTelegramApplication {

	public static void main(String[] args) {
		SpringApplication.run(BotTelegramApplication.class, args);
		System.out.println("✅ Bot Telegram iniciado correctamente!");

	}

}
