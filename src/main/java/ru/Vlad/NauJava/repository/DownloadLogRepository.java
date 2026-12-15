package ru.Vlad.NauJava.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import ru.Vlad.NauJava.entity.DownloadLog;
import ru.Vlad.NauJava.entity.ShareLink;

/**
 * Репозиторий доступа к журналу скачиваний по публичным ссылкам.
 */
@RepositoryRestResource(path = "download-logs")
public interface DownloadLogRepository extends CrudRepository<DownloadLog, Long> {

    /**
     * Подсчитывает количество скачиваний по заданной ссылке.
     *
     * @param shareLink ссылка доступа
     * @return количество записей в журнале скачиваний
     */
    long countByShareLink(ShareLink shareLink);
}
