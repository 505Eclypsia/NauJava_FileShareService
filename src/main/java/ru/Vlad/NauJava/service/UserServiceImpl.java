package ru.Vlad.NauJava.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.Vlad.NauJava.entity.Role;
import ru.Vlad.NauJava.entity.User;
import ru.Vlad.NauJava.repository.UserRepository;

import java.time.Instant;

/**
 * Реализация {@link UserService}, обеспечивающая регистрацию пользователей и инициализацию администратора.
 */
@Service
public class UserServiceImpl implements UserService {
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;

    /**
     * Создаёт сервис управления пользователями.
     *
     * @param userRepository  репозиторий пользователей
     * @param passwordEncoder кодировщик паролей BCrypt
     */
    @Autowired
    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void addUser(String username, String password) {
        String encodedPassword = passwordEncoder.encode(password);
        User user = new User();
        user.setUsername(username);
        user.setPassword(encodedPassword);
        user.setRole(Role.USER);
        user.setCreatedAt(Instant.now());
        userRepository.save(user);
    }

    @Override
    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    /**
     * Создаёт учётную запись администратора по умолчанию при первом запуске, если она отсутствует в БД.
     */
    @PostConstruct
    public void initAdmin() {
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setRole(Role.ADMIN);
            admin.setCreatedAt(Instant.now());
            userRepository.save(admin);
            System.out.println("Создан начальный пользователь: admin / admin (роль ADMIN)");
        }
    }
}
