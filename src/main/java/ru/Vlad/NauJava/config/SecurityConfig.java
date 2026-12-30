package ru.Vlad.NauJava.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;


/**
 * Конфигурация Spring Security: разграничение прав доступа по ролям и шифрование паролей.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Создаёт экземпляр конфигурации безопасности.
     */
    public SecurityConfig() {
    }

    /**
     * Настраивает цепочку фильтров безопасности HTTP-запросов.
     *
     * @param http объект конфигурации безопасности HTTP
     * @return настроенная цепочка фильтров безопасности
     * @throws Exception при ошибке настройки безопасности
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception
    {
        http.csrf(csrf -> csrf.disable()).authorizeHttpRequests((authz) -> authz
                        .requestMatchers("/registration", "/login", "/logout", "/css/**", "/share/**", "/actuator/health")
                        .permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/custom/reports/**", "/javadoc", "/javadoc/**", "/actuator/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }


    /**
     * Возвращает кодировщик паролей на базе алгоритма BCrypt.
     *
     * @return экземпляр {@link BCryptPasswordEncoder}
     */
    @Bean
    public PasswordEncoder getPasswordEncoder()
    {
        return new BCryptPasswordEncoder();
    }
}
