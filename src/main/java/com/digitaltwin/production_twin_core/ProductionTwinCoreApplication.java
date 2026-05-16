package com.digitaltwin.production_twin_core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; // <-- Додано імпорт

@SpringBootApplication
//@EnableScheduling // <-- Вмикає фонові завдання
public class ProductionTwinCoreApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProductionTwinCoreApplication.class, args);
	}
}