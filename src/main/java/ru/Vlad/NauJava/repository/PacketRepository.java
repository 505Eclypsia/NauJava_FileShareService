package ru.Vlad.NauJava.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import ru.Vlad.NauJava.entity.Packet;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Репозиторий доступа к пакетам файлов.
 */
@RepositoryRestResource(path = "packets")
public interface PacketRepository extends CrudRepository<Packet, Long> {

    /**
     * Ищет пакет по коду связанной публичной ссылки.
     *
     * @param shareLinkCode код публичной ссылки
     * @return {@link Optional} с найденным пакетом
     */
    @Query("SELECT p FROM Packet p JOIN p.shareLinks sl WHERE sl.code = :shareLinkCode")
    Optional<Packet> findByShareLinkCode (@Param("shareLinkCode") String shareLinkCode);

    /**
     * Ищет пакет по уникальному UUID хранилища.
     *
     * @param storageUUID UUID пакета
     * @return {@link Optional} с найденным пакетом
     */
    Optional<Packet> findByStorageUUID(UUID storageUUID);

    /**
     * Возвращает все пакеты указанного владельца.
     *
     * @param username логин владельца
     * @return список пакетов пользователя
     */
    List<Packet> findByOwnerUsername(String username);

    /**
     * Возвращает пакеты пользователя, созданные за указанный интервал времени.
     *
     * @param ownerId идентификатор владельца
     * @param start   начало интервала
     * @param end     конец интервала
     * @return список пакетов
     */
    List<Packet> findByOwnerIdAndCreatedAtBetween(Long ownerId, Instant start, Instant end);
}
