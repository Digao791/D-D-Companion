package com.project.dnd_companion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DndCompanionApplication {

	
	public static void main(String[] args) {
		SpringApplication.run(DndCompanionApplication.class, args);
	}

}
