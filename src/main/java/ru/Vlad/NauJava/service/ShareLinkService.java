package ru.Vlad.NauJava.service;

import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.ShareLink;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Сервис управления публичными ссылками доступа и регистрации гостевых скачиваний.
 */
public interface ShareLinkService {

    /**
     * Сводная информация о публичной ссылке доступа и её текущем статусе.
     *
     * @param id            идентификатор ссылки
     * @param code          уникальный код ссылки
     * @param maxDownloads  максимальное количество скачиваний или {@code null}
     * @param downloadCount фактическое количество скачиваний
     * @param expiresAt     срок окончания действия или {@code null}
     * @param createdAt     дата создания ссылки
     * @param status        текстовый статус ссылки
     * @param active        признак активности ссылки
     */
    record ShareLinkInfo(
            Long id,
            String code,
            Integer maxDownloads,
            long downloadCount,
            Instant expiresAt,
            Instant createdAt,
            String status,
            boolean active
    ) {
        /**
         * Вычисляет оставшееся число скачиваний по ссылке.
         *
         * @return остаток скачиваний или {@code null}, если лимит не задан
         */
        public Long remainingDownloads() {
            if (maxDownloads == null) {
                return null;
            }
            return Math.max(0L, maxDownloads - downloadCount);
        }
    }

    /**
     * Данные для отображения публичной страницы пакета гостю.
     *
     * @param linkInfo       информация о ссылке
     * @param packet         целевой пакет
     * @param files          список файлов пакета
     * @param totalSizeBytes суммарный размер файлов в байтах
     */
    record PublicShareData(
            ShareLinkInfo linkInfo,
            Packet packet,
            List<FileItem> files,
            long totalSizeBytes
    ) {
    }

    /**
     * Создаёт новую публичную ссылку доступа для пакета владельца.
     *
     * @param storageUUID  UUID пакета
     * @param maxDownloads опциональный лимит скачиваний
     * @param expiresAt    опциональный срок действия
     * @param username     логин владельца
     * @return созданная ссылка доступа
     */
    ShareLink createShareLink(UUID storageUUID, Integer maxDownloads, Instant expiresAt, String username);

    /**
     * Удаляет публичную ссылку с проверкой прав владельца пакета.
     *
     * @param storageUUID UUID пакета
     * @param linkId      идентификатор ссылки
     * @param username    логин владельца
     */
    void deleteShareLink(UUID storageUUID, Long linkId, String username);

    /**
     * Возвращает список ссылок пакета с актуальными счётчиками и статусами.
     *
     * @param packet пакет файлов
     * @return список описаний ссылок
     */
    List<ShareLinkInfo> getPacketShareLinks(Packet packet);

    /**
     * Возвращает данные активной публичной ссылки для просмотра гостем.
     *
     * @param code код ссылки
     * @return данные публичной страницы
     */
    PublicShareData getPublicShareData(String code);

    /**
     * Проверяет активность ссылки, записывает событие скачивания в журнал и возвращает пакет.
     *
     * @param code      код ссылки
     * @param ipAddress IP-адрес клиента
     * @param userAgent заголовок User-Agent клиента
     * @return целевой пакет для скачивания
     */
    Packet registerDownloadAndGetPacket(String code, String ipAddress, String userAgent);
}
