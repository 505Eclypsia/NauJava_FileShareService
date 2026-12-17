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
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
//import ru.Vlad.NauJava.command.CommandProcessor;
import ru.Vlad.NauJava.entity.FileItem;


/**
 * Конфигурация метаданных приложения, раздачи Javadoc и вспомогательных бинов.
 */
@Configuration
public class Config implements WebMvcConfigurer {
    /**
     * Создаёт экземпляр конфигурации приложения.
     */
    public Config() {
    }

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

    /**
     * Подключает статическую раздачу сгенерированной документации Javadoc по пути {@code /javadoc/**}.
     *
     * @param registry реестр обработчиков статических ресурсов
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/javadoc/**")
                .addResourceLocations(
                        "file:target/reports/apidocs/",
                        "file:target/site/apidocs/",
                        "classpath:/static/javadoc/"
                );
    }

    /**
     * Перенаправляет запросы к корневому пути {@code /javadoc} на {@code /javadoc/index.html}.
     *
     * @param registry реестр контроллеров представлений
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/javadoc", "/javadoc/index.html");
        registry.addRedirectViewController("/javadoc/", "/javadoc/index.html");
    }
}