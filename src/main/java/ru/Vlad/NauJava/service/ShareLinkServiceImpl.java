package ru.Vlad.NauJava.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.repository.DownloadLogRepository;
import ru.Vlad.NauJava.repository.FileRepository;
import ru.Vlad.NauJava.repository.ShareLinkRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Реализация {@link ShareLinkService} для генерации кодов доступа, контроля ограничений и записи журнала скачиваний.
 */
@Service
public class ShareLinkServiceImpl implements ShareLinkService {

    /** Алфавит символов для генерации уникальных кодов публичных ссылок. */
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    /** Длина генерируемого кода публичной ссылки. */
    private static final int CODE_LENGTH = 10;

    /** Криптографически стойкий генератор случайных чисел для кодов ссылок. */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ShareLinkRepository shareLinkRepository;
    private final DownloadLogStorage downloadLogStorage;
    private final FileRepository fileRepository;
    private final PacketService packetService;

    /**
     * Создаёт сервис управления публичными ссылками с абстракцией хранилища журнала скачиваний.
     *
     * @param shareLinkRepository приватный репозиторий ссылок доступа
     * @param downloadLogStorage  хранилище журнала скачиваний (PostgreSQL или Serverless YDB)
     * @param fileRepository      репозиторий файлов
     * @param packetService       сервис пакетов
     */
    @Autowired
    public ShareLinkServiceImpl(ShareLinkRepository shareLinkRepository,
                                DownloadLogStorage downloadLogStorage,
                                FileRepository fileRepository,
                                PacketService packetService) {
        this.shareLinkRepository = shareLinkRepository;
        this.downloadLogStorage = downloadLogStorage;
        this.fileRepository = fileRepository;
        this.packetService = packetService;
    }

    /**
     * Создаёт сервис управления публичными ссылками на базе JPA-репозитория журнала скачиваний.
     *
     * @param shareLinkRepository   репозиторий ссылок доступа
     * @param downloadLogRepository JPA-репозиторий журнала загрузок
     * @param fileRepository        репозиторий файлов
     * @param packetService         сервис пакетов
     */
    public ShareLinkServiceImpl(ShareLinkRepository shareLinkRepository,
                                DownloadLogRepository downloadLogRepository,
                                FileRepository fileRepository,
                                PacketService packetService) {
        this(
                shareLinkRepository,
                new DownloadLogStorageImpl(downloadLogRepository, "", "download_logs_ydb"),
                fileRepository,
                packetService
        );
    }

    @Override
    public ShareLink createShareLink(UUID storageUUID, Integer maxDownloads, Instant expiresAt, String username) {
        Packet packet = packetService.getOwnedPacket(storageUUID, username);

        if (maxDownloads != null && maxDownloads < 1) {
            throw new IllegalArgumentException("Лимит скачиваний должен быть не меньше 1.");
        }
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Срок действия ссылки должен быть в будущем.");
        }

        ShareLink shareLink = new ShareLink();
        shareLink.setCode(generateUniqueCode());
        shareLink.setMaxDownloads(maxDownloads);
        shareLink.setExpiresAt(expiresAt);
        shareLink.setCreatedAt(Instant.now());
        shareLink.setPacket(packet);
        return shareLinkRepository.save(shareLink);
    }

    @Override
    @Transactional
    public void deleteShareLink(UUID storageUUID, Long linkId, String username) {
        Packet packet = packetService.getOwnedPacket(storageUUID, username);
        ShareLink shareLink = shareLinkRepository.findById(linkId)
                .orElseThrow(() -> new ResourceNotFoundException("Ссылка не найдена."));
        if (shareLink.getPacket() == null || !shareLink.getPacket().getId().equals(packet.getId())) {
            throw new ResourceNotFoundException("Ссылка не принадлежит указанному пакету.");
        }
        if (packet.getShareLinks() != null) {
            packet.getShareLinks().removeIf(link -> link.getId().equals(linkId));
        }
        shareLinkRepository.delete(shareLink);
        downloadLogStorage.deleteByShareLinkId(linkId);
    }

    @Override
    public List<ShareLinkInfo> getPacketShareLinks(Packet packet) {
        Instant now = Instant.now();
        return shareLinkRepository.findByPacket(packet).stream()
                .sorted(Comparator.comparing(ShareLink::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(link -> toInfo(link, now))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PublicShareData getPublicShareData(String code) {
        ShareLink shareLink = shareLinkRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Ссылка не найдена."));

        ShareLinkInfo info = toInfo(shareLink, Instant.now());
        if (!info.active()) {
            throw new ResourceNotFoundException("Ссылка больше не действует.");
        }

        Packet packet = shareLink.getPacket();
        List<FileItem> files = fileRepository.findByPacket(packet);
        long totalSize = files.stream()
                .mapToLong(item -> item.getSizeBytes() != null ? item.getSizeBytes() : 0L)
                .sum();

        return new PublicShareData(info, packet, files, totalSize);
    }

    @Override
    @Transactional
    public Packet registerDownloadAndGetPacket(String code, String ipAddress, String userAgent) {
        ShareLink shareLink = shareLinkRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Ссылка не найдена."));

        Instant now = Instant.now();
        if (shareLink.getExpiresAt() != null && !shareLink.getExpiresAt().isAfter(now)) {
            throw new ResourceNotFoundException("Срок действия ссылки истёк.");
        }

        long currentDownloads = downloadLogStorage.countByShareLink(shareLink);
        if (shareLink.getMaxDownloads() != null && currentDownloads >= shareLink.getMaxDownloads()) {
            throw new ResourceNotFoundException("Лимит скачиваний по ссылке исчерпан.");
        }

        downloadLogStorage.save(shareLink, truncate(ipAddress, 255), truncate(userAgent, 255), now);

        return shareLink.getPacket();
    }

    private ShareLinkInfo toInfo(ShareLink link, Instant now) {
        long count = downloadLogStorage.countByShareLink(link);
        boolean expired = link.getExpiresAt() != null && !link.getExpiresAt().isAfter(now);
        boolean exhausted = link.getMaxDownloads() != null && count >= link.getMaxDownloads();

        String status;
        if (expired) {
            status = "Истекла";
        } else if (exhausted) {
            status = "Лимит исчерпан";
        } else {
            status = "Активна";
        }

        return new ShareLinkInfo(
                link.getId(),
                link.getCode(),
                link.getMaxDownloads(),
                count,
                link.getExpiresAt(),
                link.getCreatedAt(),
                status,
                !expired && !exhausted
        );
    }

    private String generateUniqueCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            code = sb.toString();
        } while (shareLinkRepository.findByCode(code).isPresent());
        return code;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
