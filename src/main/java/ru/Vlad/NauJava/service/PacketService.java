package ru.Vlad.NauJava.service;

import ru.Vlad.NauJava.entity.Packet;

import java.util.List;
import java.util.UUID;

/**
 * Сервис управления пакетами файлов пользователей.
 */
public interface PacketService {

    /**
     * Создаёт новый пакет для указанного пользователя.
     *
     * @param name     название пакета
     * @param username логин владельца
     * @return созданный пакет
     */
    Packet createPacket(String name, String username);

    /**
     * Удаляет пакет по ID вместе с файлами и ссылками в рамках транзакции.
     *
     * @param id идентификатор пакета
     */
    void deletePacket(Long id);

    /**
     * Удаляет пакет по UUID с проверкой прав владельца.
     *
     * @param storageUUID UUID пакета
     * @param username    логин владельца
     */
    void deletePacket(UUID storageUUID, String username);

    /**
     * Переименовывает пакет с проверкой прав владельца.
     *
     * @param storageUUID UUID пакета
     * @param newName     новое название пакета
     * @param username    логин владельца
     * @return обновлённый пакет
     */
    Packet renamePacket(UUID storageUUID, String newName, String username);

    /**
     * Возвращает пакет по UUID после проверки, что он принадлежит пользователю.
     *
     * @param storageUUID UUID пакета
     * @param username    логин владельца
     * @return найденный пакет
     */
    Packet getOwnedPacket(UUID storageUUID, String username);

    /**
     * Находит пакет по коду публичной ссылки.
     *
     * @param code код ссылки доступа
     * @return найденный пакет
     */
    Packet findByShareLinkCode(String code);

    /**
     * Возвращает все пакеты, принадлежащие указанному пользователю.
     *
     * @param username логин владельца
     * @return список пакетов
     */
    List<Packet> findByOwnerUsername(String username);
}
