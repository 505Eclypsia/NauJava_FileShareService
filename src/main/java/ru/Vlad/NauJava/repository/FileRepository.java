package ru.Vlad.NauJava.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий доступа к метаданным загруженных файлов.
 */
@RepositoryRestResource(path = "files")
public interface FileRepository extends CrudRepository<FileItem, Long> {

    /**
     * Возвращает все файлы указанного пакета.
     *
     * @param packet пакет файлов
     * @return список файлов пакета
     */
    List<FileItem> findByPacket(Packet packet);

    /**
     * Ищет файл в пакете по его имени.
     *
     * @param packet пакет файлов
     * @param name   имя файла
     * @return {@link Optional} с найденным файлом
     */
    Optional<FileItem> findByPacketAndName(Packet packet, String name);
}
