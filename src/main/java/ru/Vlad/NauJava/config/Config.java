package ru.Vlad.NauJava.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
//import ru.Vlad.NauJava.command.CommandProcessor;
import ru.Vlad.NauJava.entity.FileItem;


/**
 * Конфигурация метаданных приложения и вспомогательных бинов.
 */
@Configuration
public class Config {
    @org.springframework.beans.factory.annotation.Value("${app.name}")
    private String appName;

    @org.springframework.beans.factory.annotation.Value("${app.version}")
    private String appVersion;

    /**
     * Возвращает название приложения из конфигурации.
     *
     * @return название приложения
     */
    public String getAppName() {
        return appName;
    }

    /**
     * Возвращает версию приложения из конфигурации.
     *
     * @return версия приложения
     */
    public String getAppVersion() {
        return appVersion;
    }

    /**
     * Создаёт контейнер-синглтон для хранения списка файлов в рамках конфигурации.
     *
     * @return список элементов файлов
     */
    @Bean
    @Scope(value = BeanDefinition.SCOPE_SINGLETON)
    public List<FileItem> fileContainer() {
        return new ArrayList<>();
    }
}