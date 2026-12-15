package ru.Vlad.NauJava.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.repository.FileRepository;
import ru.Vlad.NauJava.repository.PacketRepository;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Реализация {@link FileService} для локального файлового хранилища с привязкой к каталогу {@code storageUUID}.
 */
@Service
public class FileServiceImpl implements FileService {

    private final FileRepository fileRepository;
    private final PacketRepository packetRepository;
    private final PacketService packetService;

    @Value("${app.storage.path:uploads}")
    private String storagePath = "uploads";

    /**
     * Создаёт сервис управления файлами.
     *
     * @param fileRepository   репозиторий файлов
     * @param packetRepository репозиторий пакетов
     * @param packetService    сервис пакетов для проверки прав владельца
     */
    @Autowired
    public FileServiceImpl(FileRepository fileRepository,
                           PacketRepository packetRepository,
                           PacketService packetService) {
        this.fileRepository = fileRepository;
        this.packetRepository = packetRepository;
        this.packetService = packetService;
    }

    @Override
    public FileItem uploadFile(UUID storageUUID, MultipartFile file, String username) {
        Packet packet = packetService.getOwnedPacket(storageUUID, username);

        if (file == null || file.isEmpty() || file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()) {
            throw new IllegalArgumentException("Файл не выбран или пуст");
        }

        String fileName = Path.of(file.getOriginalFilename()).getFileName().toString();
        if (fileName.isBlank() || fileName.equals(".") || fileName.equals("..")) {
            throw new IllegalArgumentException("Некорректное имя файла");
        }

        Path folder = Paths.get(storagePath, storageUUID.toString());
        Path target = folder.resolve(fileName);

        try {
            Files.createDirectories(folder);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось сохранить файл", e);
        }

        Instant now = Instant.now();
        FileItem item = fileRepository.findByPacketAndName(packet, fileName).orElseGet(FileItem::new);
        item.setName(fileName);
        item.setSizeBytes(file.getSize());
        item.setCreatedAt(now);
        item.setPacket(packet);

        packet.setChangedAt(now);
        packetRepository.save(packet);

        return fileRepository.save(item);
    }

    @Override
    public FileItem renameFile(UUID storageUUID, Long id, String newName, String username) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Имя файла не может быть пустым");
        }

        String cleanNewName = Path.of(newName.trim()).getFileName().toString();
        if (cleanNewName.isBlank() || cleanNewName.equals(".") || cleanNewName.equals("..")) {
            throw new IllegalArgumentException("Некорректное имя файла");
        }

        FileItem fileItem = getOwnedFile(storageUUID, id, username);
        Packet packet = fileItem.getPacket();

        if (fileItem.getName().equals(cleanNewName)) {
            return fileItem;
        }

        if (fileRepository.findByPacketAndName(packet, cleanNewName).isPresent()) {
            throw new IllegalArgumentException("Файл с именем \"" + cleanNewName + "\" уже существует в пакете");
        }

        Path folder = Paths.get(storagePath, storageUUID.toString());
        Path source = folder.resolve(fileItem.getName());
        Path target = folder.resolve(cleanNewName);

        try {
            if (Files.exists(source)) {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось переименовать файл на диске", e);
        }

        fileItem.setName(cleanNewName);
        packet.setChangedAt(Instant.now());
        packetRepository.save(packet);

        return fileRepository.save(fileItem);
    }

    @Override
    public void deleteById(UUID storageUUID, Long id, String username) {
        FileItem fileItem = getOwnedFile(storageUUID, id, username);
        Packet packet = fileItem.getPacket();

        Path filePath = Paths.get(storagePath, storageUUID.toString(), fileItem.getName());
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось удалить файл с диска", e);
        }

        fileRepository.delete(fileItem);
        packet.setChangedAt(Instant.now());
        packetRepository.save(packet);
    }

    @Override
    public FileItem getOwnedFile(UUID storageUUID, Long id, String username) {
        FileItem fileItem = fileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Файл с id " + id + " не найден"));
        Packet packet = fileItem.getPacket();
        if (packet == null || packet.getStorageUUID() == null || !packet.getStorageUUID().equals(storageUUID)) {
            throw new ResourceNotFoundException("Файл не принадлежит указанному пакету");
        }
        if (packet.getOwner() == null || !packet.getOwner().getUsername().equals(username)) {
            throw new AccessDeniedException("Нет доступа к этому файлу");
        }
        return fileItem;
    }

    @Override
    public Path resolveFilePath(Packet packet, FileItem fileItem) {
        Path filePath = Paths.get(storagePath, packet.getStorageUUID().toString(), fileItem.getName());
        if (!Files.exists(filePath)) {
            throw new ResourceNotFoundException("Файл не найден на диске: " + fileItem.getName());
        }
        return filePath;
    }

    @Override
    public void writePacketAsZip(Packet packet, OutputStream outputStream) {
        Path folder = Paths.get(storagePath, packet.getStorageUUID().toString());
        List<FileItem> files = fileRepository.findByPacket(packet);

        try (ZipOutputStream zipOut = new ZipOutputStream(outputStream)) {
            for (FileItem item : files) {
                Path filePath = folder.resolve(item.getName());
                if (Files.exists(filePath)) {
                    zipOut.putNextEntry(new ZipEntry(item.getName()));
                    Files.copy(filePath, zipOut);
                    zipOut.closeEntry();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось сформировать ZIP-архив", e);
        }
    }
}