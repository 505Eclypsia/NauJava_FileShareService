package ru.Vlad.NauJava.service;

import ru.Vlad.NauJava.entity.User;

/**
 * Сервис регистрации и поиска пользователей системы.
 */
public interface UserService {

    /**
     * Регистрирует нового пользователя с ролью {@code USER} и хэшированием пароля BCrypt.
     *
     * @param username логин пользователя
     * @param password исходный пароль
     */
    void addUser (String username, String password);

    /**
     * Ищет пользователя по логину.
     *
     * @param username логин пользователя
     * @return найденный пользователь или {@code null}
     */
    User findByUsername(String username);
}
