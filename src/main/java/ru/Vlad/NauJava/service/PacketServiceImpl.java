package ru.Vlad.NauJava.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.util.FileSystemUtils;
import ru.Vlad.NauJava.dao.PacketRepositoryCustom;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.entity.User;
import ru.Vlad.NauJava.repository.FileRepository;
import ru.Vlad.NauJava.repository.PacketRepository;
import ru.Vlad.NauJava.repository.ShareLinkRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Реализация {@link PacketService} с транзакционным каскадным удалением пакетов в БД и на диске.
 */
@Service
public class PacketServiceImpl implements PacketService{
    private final ShareLinkRepository shareLinkRepository;
    private final FileRepository fileRepository;
    private final PacketRepository packetRepository;
    private final PacketRepositoryCustom packetRepositoryCustom;
    private final PlatformTransactionManager transactionManager;
    private final UserServiceImpl userService;
    private final DownloadLogStorage downloadLogStorage;

    @Value("${app.storage.path:uploads}")
    private String storagePath = "uploads";

    /**
     * Создаёт сервис управления пакетами файлов.
     *
     * @param shareLinkRepository    репозиторий ссылок доступа
     * @param fileRepository         репозиторий файлов
     * @param packetRepository       репозиторий пакетов
     * @param packetRepositoryCustom пользовательский DAO-репозиторий пакетов
     * @param transactionManager     менеджер транзакций для каскадного удаления
     * @param userService            сервис пользователей
     */
    public PacketServiceImpl(ShareLinkRepository shareLinkRepository,
                             FileRepository fileRepository,
                             PacketRepository packetRepository,
                             PacketRepositoryCustom packetRepositoryCustom,
                             PlatformTransactionManager transactionManager,
                             UserServiceImpl userService) {
        this(shareLinkRepository, fileRepository, packetRepository, packetRepositoryCustom, transactionManager, userService, null);
    }

    /**
     * Создаёт сервис управления пакетами файлов с очисткой облачного журнала скачиваний.
     *
     * @param shareLinkRepository    репозиторий ссылок доступа
     * @param fileRepository         репозиторий файлов
     * @param packetRepository       репозиторий пакетов
     * @param packetRepositoryCustom пользовательский DAO-репозиторий пакетов
     * @param transactionManager     менеджер транзакций для каскадного удаления
     * @param userService            сервис пользователей
     * @param downloadLogStorage     хранилище журнала скачиваний
     */
    @Autowired
    public PacketServiceImpl(ShareLinkRepository shareLinkRepository,
                             FileRepository fileRepository,
                             PacketRepository packetRepository,
                             PacketRepositoryCustom packetRepositoryCustom,
                             PlatformTransactionManager transactionManager,
                             UserServiceImpl userService,
                             DownloadLogStorage downloadLogStorage) {
        this.shareLinkRepository = shareLinkRepository;
        this.fileRepository = fileRepository;
        this.packetRepository = packetRepository;
        this.packetRepositoryCustom = packetRepositoryCustom;
        this.transactionManager = transactionManager;
        this.userService = userService;
        this.downloadLogStorage = downloadLogStorage;
    }

    @Override
    public Packet createPacket(String name, String username) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название пакета не может быть пустым");
        }
        User user = userService.findByUsername(username);
        if (user == null) {
            throw new ResourceNotFoundException("Пользователь не найден: " + username);
        }
        Packet packet = new Packet();
        packet.setName(name.trim());
        packet.setOwner(user);
        packet.setStorageUUID(UUID.randomUUID());
        packet.setCreatedAt(Instant.now());
        packet.setChangedAt(Instant.now());
        return packetRepository.save(packet);
    }

    @Override
    public Packet getOwnedPacket(UUID storageUUID, String username) {
        Packet packet = packetRepository.findByStorageUUID(storageUUID)
                .orElseThrow(() -> new ResourceNotFoundException("Пакет не найден"));
        if (packet.getOwner() == null || !packet.getOwner().getUsername().equals(username)) {
            throw new AccessDeniedException("Нет доступа к этому пакету");
        }
        return packet;
    }

    @Override
    public Packet renamePacket(UUID storageUUID, String newName, String username) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Название пакета не может быть пустым");
        }
        Packet packet = getOwnedPacket(storageUUID, username);
        packet.setName(newName.trim());
        packet.setChangedAt(Instant.now());
        return packetRepository.save(packet);
    }

    @Override
    public void deletePacket(UUID storageUUID, String username) {
        Packet packet = getOwnedPacket(storageUUID, username);
        deletePacket(packet.getId());
    }

    @Override
    public void deletePacket(Long id) {
        TransactionStatus status = transactionManager.getTransaction(new DefaultTransactionDefinition());
        UUID storageUUID;
        List<Long> deletedLinkIds = List.of();
        try
        {
            Packet packet = packetRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Пакет с id " + id + " не найден"));
            storageUUID = packet.getStorageUUID();

            List<FileItem> files = fileRepository.findByPacket(packet);
            for (FileItem file : files){
                fileRepository.delete(file);
            }

            List<ShareLink> shareLinks = shareLinkRepository.findByPacket(packet);
            deletedLinkIds = shareLinks.stream()
                    .map(ShareLink::getId)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            for (ShareLink shareLink : shareLinks){
                shareLinkRepository.delete(shareLink);
            }

            packetRepository.delete(packet);
            transactionManager.commit(status);
        }
        catch (RuntimeException ex)
        {
            transactionManager.rollback(status);
            throw ex;
        }

        if (downloadLogStorage != null) {
            for (Long linkId : deletedLinkIds) {
                downloadLogStorage.deleteByShareLinkId(linkId);
            }
        }

        if (storageUUID != null) {
            Path packetDir = Paths.get(storagePath, storageUUID.toString());
            try {
                FileSystemUtils.deleteRecursively(packetDir);
            } catch (IOException e) {
                throw new RuntimeException("Не удалось удалить файлы пакета с диска", e);
            }
        }
    }

    @Override
    public Packet findByShareLinkCode(String code) {
        Optional<Packet> packet = packetRepository.findByShareLinkCode(code);
        return packet.orElseThrow(() -> new ResourceNotFoundException("Пакет с кодом ссылки " + code + " не найден."));
    }

    /**
     * Возвращает пакеты пользователя, созданные за указанный интервал времени.
     *
     * @param ownerId идентификатор владельца
     * @param start   начало интервала
     * @param end     конец интервала
     * @return список пакетов
     */
    public List<Packet> findByOwnerAndCreatedAtBetween(Long ownerId, Instant start, Instant end) {
        return packetRepositoryCustom.findByOwnerAndCreatedAtBetween(ownerId, start, end);
    }

    @Override
    public List<Packet> findByOwnerUsername(String username){
        return packetRepository.findByOwnerUsername(username);
    }
}
