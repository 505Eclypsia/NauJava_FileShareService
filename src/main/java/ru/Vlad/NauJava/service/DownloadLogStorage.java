package ru.Vlad.NauJava.service;

import ru.Vlad.NauJava.entity.ShareLink;

import java.time.Instant;
import java.util.List;

/**
 * Абстракция хранилища журнала гостевых скачиваний (PostgreSQL локально или Serverless YDB в облаке).
 */
public interface DownloadLogStorage {

    /**
     * Возвращает количество зафиксированных скачиваний по заданной ссылке.
     *
     * @param shareLink ссылка доступа
     * @return количество скачиваний
     */
    long countByShareLink(ShareLink shareLink);

    /**
     * Сохраняет запись о гостевом скачивании пакета по публичной ссылке.
     *
     * @param shareLink ссылка доступа
     * @param ipAddress IP-адрес клиента
     * @param userAgent заголовок User-Agent клиента
     * @param createdAt время скачивания
     */
    void save(ShareLink shareLink, String ipAddress, String userAgent, Instant createdAt);

    /**
     * Возвращает список заголовков {@code User-Agent} всех зафиксированных скачиваний для аналитики.
     *
     * @return список значений {@code User-Agent}
     */
    List<String> findAllUserAgents();

    /**
     * Удаляет записи журнала скачиваний, связанные с указанной ссылкой.
     *
     * @param shareLinkId идентификатор удаляемой ссылки
     */
    void deleteByShareLinkId(Long shareLinkId);
}
