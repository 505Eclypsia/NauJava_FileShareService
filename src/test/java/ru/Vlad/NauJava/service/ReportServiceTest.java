package ru.Vlad.NauJava.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.IContext;
import ru.Vlad.NauJava.entity.DownloadLog;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.Report;
import ru.Vlad.NauJava.entity.ReportStatus;
import ru.Vlad.NauJava.repository.DownloadLogRepository;
import ru.Vlad.NauJava.repository.PacketRepository;
import ru.Vlad.NauJava.repository.ReportRepository;
import ru.Vlad.NauJava.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

class ReportServiceTest {

    @Test
    void detectBrowser_recognizesMajorBrowsers() {
        Assertions.assertEquals("Microsoft Edge",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Chrome/120.0.0.0 Safari/537.36 Edg/120.0.0.0"));
        Assertions.assertEquals("Opera",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Chrome/120.0.0.0 Safari/537.36 OPR/106.0.0.0"));
        Assertions.assertEquals("Яндекс.Браузер",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Chrome/120.0.0.0 YaBrowser/24.1.0 Safari/537.36"));
        Assertions.assertEquals("Google Chrome",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Chrome/120.0.0.0 Safari/537.36"));
        Assertions.assertEquals("Mozilla Firefox",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Gecko/20100101 Firefox/122.0"));
        Assertions.assertEquals("Safari",
                ReportServiceImpl.detectBrowser("Mozilla/5.0 Version/17.0 Safari/605.1.15"));
        Assertions.assertEquals(ReportServiceImpl.UNKNOWN_BROWSER,
                ReportServiceImpl.detectBrowser(" "));
    }

    @Test
    void generateReportContent_collectsDownloadStatsAndPopularBrowser() {
        ReportRepository reportRepo = Mockito.mock(ReportRepository.class);
        UserRepository userRepo = Mockito.mock(UserRepository.class);
        PacketRepository packetRepo = Mockito.mock(PacketRepository.class);
        DownloadLogRepository downloadLogRepo = Mockito.mock(DownloadLogRepository.class);
        TemplateEngine templateEngine = Mockito.mock(TemplateEngine.class);

        Report report = new Report(ReportStatus.CREATED);
        report.setId(1L);

        DownloadLog log1 = new DownloadLog();
        log1.setUserAgent("Mozilla/5.0 Chrome/120.0.0.0 Safari/537.36");
        DownloadLog log2 = new DownloadLog();
        log2.setUserAgent("Mozilla/5.0 Chrome/121.0.0.0 Safari/537.36");
        DownloadLog log3 = new DownloadLog();
        log3.setUserAgent("Mozilla/5.0 Firefox/122.0");

        Packet packet = new Packet();
        packet.setId(10L);
        packet.setName("Archive");

        Mockito.when(userRepo.count()).thenReturn(4L);
        Mockito.when(packetRepo.findAll()).thenReturn(List.of(packet));
        Mockito.when(downloadLogRepo.findAll()).thenReturn(List.of(log1, log2, log3));
        Mockito.when(reportRepo.findById(1L)).thenReturn(Optional.of(report));
        Mockito.when(templateEngine.process(eq("report"), any(IContext.class))).thenReturn("<html>report</html>");

        ReportServiceImpl service = new ReportServiceImpl(
                reportRepo, userRepo, packetRepo, downloadLogRepo, templateEngine);

        service.generateReportContent(1L);

        ArgumentCaptor<IContext> contextCaptor = ArgumentCaptor.forClass(IContext.class);
        Mockito.verify(templateEngine).process(eq("report"), contextCaptor.capture());

        IContext capturedContext = contextCaptor.getValue();
        Assertions.assertEquals(4L, capturedContext.getVariable("userCount"));
        Assertions.assertEquals(3L, capturedContext.getVariable("downloadCount"));
        Assertions.assertEquals("Google Chrome", capturedContext.getVariable("popularBrowser"));

        Mockito.verify(reportRepo).save(report);
        Assertions.assertEquals(ReportStatus.COMPLETED, report.getStatus());
        Assertions.assertEquals("<html>report</html>", report.getContent());
    }
}
