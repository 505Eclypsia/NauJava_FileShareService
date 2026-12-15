package ru.Vlad.NauJava.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import ru.Vlad.NauJava.entity.DownloadLog;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.repository.DownloadLogRepository;
import ru.Vlad.NauJava.repository.FileRepository;
import ru.Vlad.NauJava.repository.ShareLinkRepository;
import ru.Vlad.NauJava.service.ShareLinkService.PublicShareData;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;

class ShareLinkServiceTest {

    @Test
    void createShareLink_withOptionalNullLimits_succeeds() {
        ShareLinkRepository linkRepo = Mockito.mock(ShareLinkRepository.class);
        DownloadLogRepository logRepo = Mockito.mock(DownloadLogRepository.class);
        FileRepository fileRepo = Mockito.mock(FileRepository.class);
        PacketService packetService = Mockito.mock(PacketService.class);

        UUID uuid = UUID.randomUUID();
        Packet packet = new Packet();
        packet.setId(1L);
        packet.setStorageUUID(uuid);

        Mockito.when(packetService.getOwnedPacket(uuid, "alice")).thenReturn(packet);
        Mockito.when(linkRepo.findByCode(any())).thenReturn(Optional.empty());
        Mockito.when(linkRepo.save(any(ShareLink.class))).thenAnswer(inv -> inv.getArgument(0));

        ShareLinkService service = new ShareLinkServiceImpl(linkRepo, logRepo, fileRepo, packetService);
        ShareLink created = service.createShareLink(uuid, null, null, "alice");

        Assertions.assertNotNull(created.getCode());
        Assertions.assertEquals(10, created.getCode().length());
        Assertions.assertNull(created.getMaxDownloads());
        Assertions.assertNull(created.getExpiresAt());
        Assertions.assertEquals(packet, created.getPacket());
    }

    @Test
    void createShareLink_invalidLimits_throwsIllegalArgumentException() {
        ShareLinkRepository linkRepo = Mockito.mock(ShareLinkRepository.class);
        DownloadLogRepository logRepo = Mockito.mock(DownloadLogRepository.class);
        FileRepository fileRepo = Mockito.mock(FileRepository.class);
        PacketService packetService = Mockito.mock(PacketService.class);

        UUID uuid = UUID.randomUUID();
        Mockito.when(packetService.getOwnedPacket(uuid, "alice")).thenReturn(new Packet());

        ShareLinkService service = new ShareLinkServiceImpl(linkRepo, logRepo, fileRepo, packetService);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.createShareLink(uuid, 0, null, "alice"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.createShareLink(uuid, 5, Instant.now().minus(1, ChronoUnit.HOURS), "alice"));
    }

    @Test
    void getPublicShareData_activeUnlimitedLink_returnsFilesAndTotalSize() {
        ShareLinkRepository linkRepo = Mockito.mock(ShareLinkRepository.class);
        DownloadLogRepository logRepo = Mockito.mock(DownloadLogRepository.class);
        FileRepository fileRepo = Mockito.mock(FileRepository.class);
        PacketService packetService = Mockito.mock(PacketService.class);

        Packet packet = new Packet();
        packet.setId(10L);
        packet.setName("Docs");

        ShareLink link = new ShareLink();
        link.setId(5L);
        link.setCode("abc1234567");
        link.setMaxDownloads(null);
        link.setExpiresAt(null);
        link.setPacket(packet);

        FileItem f1 = new FileItem(1L, "a.txt", 100L, Instant.now());
        FileItem f2 = new FileItem(2L, "b.txt", 250L, Instant.now());

        Mockito.when(linkRepo.findByCode("abc1234567")).thenReturn(Optional.of(link));
        Mockito.when(logRepo.countByShareLink(link)).thenReturn(3L);
        Mockito.when(fileRepo.findByPacket(packet)).thenReturn(List.of(f1, f2));

        ShareLinkService service = new ShareLinkServiceImpl(linkRepo, logRepo, fileRepo, packetService);
        PublicShareData data = service.getPublicShareData("abc1234567");

        Assertions.assertTrue(data.linkInfo().active());
        Assertions.assertEquals("Активна", data.linkInfo().status());
        Assertions.assertNull(data.linkInfo().remainingDownloads());
        Assertions.assertEquals(2, data.files().size());
        Assertions.assertEquals(350L, data.totalSizeBytes());
    }

    @Test
    void getPublicShareData_expiredOrExhausted_throwsNotFound() {
        ShareLinkRepository linkRepo = Mockito.mock(ShareLinkRepository.class);
        DownloadLogRepository logRepo = Mockito.mock(DownloadLogRepository.class);
        FileRepository fileRepo = Mockito.mock(FileRepository.class);
        PacketService packetService = Mockito.mock(PacketService.class);

        ShareLink expiredLink = new ShareLink();
        expiredLink.setCode("expired");
        expiredLink.setExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES));

        ShareLink exhaustedLink = new ShareLink();
        exhaustedLink.setCode("exhausted");
        exhaustedLink.setMaxDownloads(2);

        Mockito.when(linkRepo.findByCode("expired")).thenReturn(Optional.of(expiredLink));
        Mockito.when(linkRepo.findByCode("exhausted")).thenReturn(Optional.of(exhaustedLink));
        Mockito.when(logRepo.countByShareLink(exhaustedLink)).thenReturn(2L);

        ShareLinkService service = new ShareLinkServiceImpl(linkRepo, logRepo, fileRepo, packetService);

        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.getPublicShareData("expired"));
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.getPublicShareData("exhausted"));
    }

    @Test
    void registerDownloadAndGetPacket_logsDownloadAndRejectsOverLimit() {
        ShareLinkRepository linkRepo = Mockito.mock(ShareLinkRepository.class);
        DownloadLogRepository logRepo = Mockito.mock(DownloadLogRepository.class);
        FileRepository fileRepo = Mockito.mock(FileRepository.class);
        PacketService packetService = Mockito.mock(PacketService.class);

        Packet packet = new Packet();
        packet.setId(7L);

        ShareLink link = new ShareLink();
        link.setCode("code123");
        link.setMaxDownloads(1);
        link.setPacket(packet);

        Mockito.when(linkRepo.findByCode("code123")).thenReturn(Optional.of(link));
        Mockito.when(logRepo.countByShareLink(link)).thenReturn(0L).thenReturn(1L);

        ShareLinkService service = new ShareLinkServiceImpl(linkRepo, logRepo, fileRepo, packetService);

        Packet result = service.registerDownloadAndGetPacket("code123", "127.0.0.1", "Chrome/120.0");
        Assertions.assertEquals(packet, result);

        ArgumentCaptor<DownloadLog> logCaptor = ArgumentCaptor.forClass(DownloadLog.class);
        Mockito.verify(logRepo).save(logCaptor.capture());
        Assertions.assertEquals("127.0.0.1", logCaptor.getValue().getIpAdress());
        Assertions.assertEquals("Chrome/120.0", logCaptor.getValue().getUserAgent());
        Assertions.assertEquals(link, logCaptor.getValue().getShareLink());

        Assertions.assertThrows(ResourceNotFoundException.class,
                () -> service.registerDownloadAndGetPacket("code123", "127.0.0.1", "Chrome/120.0"));
    }
}
