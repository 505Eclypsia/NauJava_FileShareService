package ru.Vlad.NauJava.dao;

import ru.Vlad.NauJava.entity.Packet;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Пользовательский DAO-интерфейс для сложных Criteria API запросов к пакетам.
 */
public interface PacketRepositoryCustom {

    /**
     * Ищет пакет по коду публичной ссылки через Criteria API.
     *
     * @param shareLinkCode код ссылки доступа
     * @return {@link Optional} с найденным пакетом
     */
    Optional<Packet> findByShareLinkCode(String shareLinkCode);

    /**
     * Ищет пакеты владельца, созданные в заданном временном диапазоне.
     *
     * @param ownerId идентификатор владельца
     * @param start   начало периода
     * @param end     конец периода
     * @return список пакетов
     */
    List<Packet> findByOwnerAndCreatedAtBetween(Long ownerId, Instant start, Instant end);
}
