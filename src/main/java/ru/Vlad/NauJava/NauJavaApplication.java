package ru.Vlad.NauJava;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Главный класс запуска Spring Boot приложения FileShareService.
 */
@SpringBootApplication
public class NauJavaApplication {

	/**
	 * Создаёт экземпляр главного класса приложения.
	 */
	public NauJavaApplication() {
	}

	/**
	 * Точка входа в приложение.
	 *
	 * @param args аргументы командной строки
	 */
	public static void main(String[] args) {
		SpringApplication.run(NauJavaApplication.class, args);
	}

}
