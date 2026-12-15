package ru.Vlad.NauJava.service;

import org.springframework.web.multipart.MultipartFile;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;

import java.io.OutputStream;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Сервис управления файлами в пакетах и формирования ZIP-архивов.
 */
public interface FileService
{
    /**
     * Сохраняет загруженный файл на диск и регистрирует его в пакете.
     *
     * @param storageUUID UUID пакета
     * @param file        загруженный файл
     * @param username    логин владельца пакета
     * @return сохранённая сущность {@link FileItem}
     */
    FileItem uploadFile(UUID storageUUID, MultipartFile file, String username);

    /**
     * Переименовывает файл в пакете на диске и в базе данных.
     *
     * @param storageUUID UUID пакета
     * @param id          идентификатор файла
     * @param newName     новое имя файла
     * @param username    логин владельца
     * @return обновлённый файл
     */
    FileItem renameFile(UUID storageUUID, Long id, String newName, String username);

    /**
     * Удаляет файл из базы данных и с диска.
     *
     * @param storageUUID UUID пакета
     * @param id          идентификатор файла
     * @param username    логин владельца
     */
    void deleteById(UUID storageUUID, Long id, String username);

    /**
     * Возвращает файл пакета с проверкой принадлежности владельцу.
     *
     * @param storageUUID UUID пакета
     * @param id          идентификатор файла
     * @param username    логин владельца
     * @return сущность {@link FileItem}
     */
    FileItem getOwnedFile(UUID storageUUID, Long id, String username);

    /**
     * Возвращает путь к файлу в файловой системе и проверяет его наличие на диске.
     *
     * @param packet   пакет-владелец
     * @param fileItem сущность файла
     * @return путь к файлу на диске
     */
    Path resolveFilePath(Packet packet, FileItem fileItem);

    /**
     * Записывает все файлы указанного пакета в ZIP-поток.
     *
     * @param packet       пакет файлов
     * @param outputStream выходной поток для записи архива
     */
    void writePacketAsZip(Packet packet, OutputStream outputStream);
}