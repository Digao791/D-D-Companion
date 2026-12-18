package com.project.dnd_companion;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DndCompanionApplication {

	public static void main(String[] args) {
		SpringApplication.run(DndCompanionApplication.class, args);
	}

	@Bean
	CommandLineRunner chatSmokeTest(ChatClient.Builder builder)
	{
		return args -> {
			ChatClient chatClient = builder.build();
			String answer = chatClient.prompt()
				.user("Say Hello in one sentence, as a Wizard would say")
				.call()
				.content();
			System.out.println(answer);
		};
	}

}
