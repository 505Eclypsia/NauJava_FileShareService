package ru.Vlad.NauJava.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.ShareLink;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий управления публичными ссылками доступа.
 */
@RepositoryRestResource(path = "share-links")
public interface ShareLinkRepository extends CrudRepository<ShareLink, Long> {

    /**
     * Ищет ссылку доступа по её уникальному коду.
     *
     * @param code код ссылки
     * @return {@link Optional} со ссылкой доступа
     */
    Optional<ShareLink> findByCode(String code);

    /**
     * Возвращает все ссылки указанного пакета.
     *
     * @param packet пакет файлов
     * @return список ссылок доступа
     */
    List<ShareLink> findByPacket(Packet packet);

    /**
     * Находит ссылки, срок действия которых истёк до указанной даты.
     *
     * @param date граничная дата
     * @return список истёкших ссылок
     */
    List<ShareLink> findByExpiresAtBefore(Instant date);
}