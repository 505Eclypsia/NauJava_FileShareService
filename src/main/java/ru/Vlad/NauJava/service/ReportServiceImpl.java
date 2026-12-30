package ru.Vlad.NauJava.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.Report;
import ru.Vlad.NauJava.entity.ReportStatus;
import ru.Vlad.NauJava.repository.DownloadLogRepository;
import ru.Vlad.NauJava.repository.PacketRepository;
import ru.Vlad.NauJava.repository.ReportRepository;
import ru.Vlad.NauJava.repository.UserRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Реализация сервиса {@link ReportService} с многопоточным сбором метрик и генерацией HTML-отчёта.
 */
@Service
public class ReportServiceImpl implements ReportService {

    /** Значение популярного браузера при отсутствии записей о скачиваниях. */
    public static final String NO_DOWNLOADS_BROWSER = "Нет данных";

    /** Значение браузера при пустом заголовке User-Agent. */
    public static final String UNKNOWN_BROWSER = "Не определён";

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final PacketRepository packetRepository;
    private final DownloadLogStorage downloadLogStorage;
    private final TemplateEngine templateEngine;

    /**
     * Создаёт экземпляр сервиса отчётов с хранилищем журнала скачиваний.
     *
     * @param reportRepository   репозиторий отчётов
     * @param userRepository     репозиторий пользователей
     * @param packetRepository   репозиторий пакетов
     * @param downloadLogStorage хранилище журнала скачиваний (PostgreSQL или Serverless YDB)
     * @param templateEngine     шаблонизатор Thymeleaf для рендеринга HTML-отчёта
     */
    @Autowired
    public ReportServiceImpl(ReportRepository reportRepository,
                             UserRepository userRepository,
                             PacketRepository packetRepository,
                             DownloadLogStorage downloadLogStorage,
                             TemplateEngine templateEngine) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.packetRepository = packetRepository;
        this.downloadLogStorage = downloadLogStorage;
        this.templateEngine = templateEngine;
    }

    /**
     * Создаёт экземпляр сервиса отчётов с локальным JPA-репозиторием журнала скачиваний.
     *
     * @param reportRepository      репозиторий отчётов
     * @param userRepository        репозиторий пользователей
     * @param packetRepository      репозиторий пакетов
     * @param downloadLogRepository репозиторий журнала скачиваний
     * @param templateEngine        шаблонизатор Thymeleaf для рендеринга HTML-отчёта
     */
    public ReportServiceImpl(ReportRepository reportRepository,
                             UserRepository userRepository,
                             PacketRepository packetRepository,
                             DownloadLogRepository downloadLogRepository,
                             TemplateEngine templateEngine) {
        this(
                reportRepository,
                userRepository,
                packetRepository,
                new DownloadLogStorageImpl(downloadLogRepository, "", "download_logs_ydb"),
                templateEngine
        );
    }

    @Override
    public Long createReport() {
        Report report = new Report(ReportStatus.CREATED);
        Report saved = reportRepository.save(report);
        return saved.getId();
    }

    @Override
    public void generateReportAsync(Long reportId) {
        CompletableFuture.runAsync(() -> generateReportContent(reportId), task -> {
            Thread thread = new Thread(task, "report-async-" + reportId);
            thread.setDaemon(true);
            thread.start();
        });
    }

    /**
     * Выполняет многопоточный сбор статистики и сохраняет сформированный HTML-отчёт в БД.
     *
     * @param reportId идентификатор отчёта
     */
    protected void generateReportContent(Long reportId) {
        Thread currentThread = Thread.currentThread();
        ClassLoader previousClassLoader = currentThread.getContextClassLoader();
        currentThread.setContextClassLoader(ReportServiceImpl.class.getClassLoader());

        long totalStartTime = System.currentTimeMillis();

        AtomicLong userCount = new AtomicLong();
        AtomicLong userCalcTime = new AtomicLong();

        AtomicReference<List<Packet>> packetsRef = new AtomicReference<>(new ArrayList<>());
        AtomicLong packetsCalcTime = new AtomicLong();

        AtomicLong downloadCount = new AtomicLong();
        AtomicReference<String> popularBrowserRef = new AtomicReference<>(NO_DOWNLOADS_BROWSER);
        AtomicLong downloadsCalcTime = new AtomicLong();

        try {
            Thread userThread = new Thread(() -> {
                long start = System.currentTimeMillis();
                userCount.set(userRepository.count());
                userCalcTime.set(System.currentTimeMillis() - start);
            });

            Thread packetsThread = new Thread(() -> {
                long start = System.currentTimeMillis();
                List<Packet> list = new ArrayList<>();
                packetRepository.findAll().forEach(list::add);
                packetsRef.set(list);
                packetsCalcTime.set(System.currentTimeMillis() - start);
            });

            Thread downloadsThread = new Thread(() -> {
                long start = System.currentTimeMillis();
                long totalDownloads = 0L;
                Map<String, Long> browserCounts = new HashMap<>();

                for (String userAgent : downloadLogStorage.findAllUserAgents()) {
                    totalDownloads++;
                    String browser = detectBrowser(userAgent);
                    browserCounts.merge(browser, 1L, Long::sum);
                }

                downloadCount.set(totalDownloads);
                if (totalDownloads > 0) {
                    String topBrowser = browserCounts.entrySet().stream()
                            .max(Map.Entry.<String, Long>comparingByValue()
                                    .thenComparing(Map.Entry.comparingByKey()))
                            .map(Map.Entry::getKey)
                            .orElse(NO_DOWNLOADS_BROWSER);
                    popularBrowserRef.set(topBrowser);
                }
                downloadsCalcTime.set(System.currentTimeMillis() - start);
            });

            userThread.start();
            packetsThread.start();
            downloadsThread.start();

            userThread.join();
            packetsThread.join();
            downloadsThread.join();

            long totalTime = System.currentTimeMillis() - totalStartTime;
            Context context = new Context();
            context.setVariable("userCount", userCount.get());
            context.setVariable("userCalcTime", userCalcTime.get());
            context.setVariable("packets", packetsRef.get());
            context.setVariable("packetsCalcTime", packetsCalcTime.get());
            context.setVariable("downloadCount", downloadCount.get());
            context.setVariable("popularBrowser", popularBrowserRef.get());
            context.setVariable("downloadsCalcTime", downloadsCalcTime.get());
            context.setVariable("totalTime", totalTime);

            String htmlContent = templateEngine.process("report", context);

            Report report = reportRepository.findById(reportId).orElseThrow();
            report.setStatus(ReportStatus.COMPLETED);
            report.setContent(htmlContent);
            reportRepository.save(report);

        } catch (Exception ex) {
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report != null) {
                report.setStatus(ReportStatus.ERROR);
                report.setContent("Ошибка при генерации: " + ex.getMessage());
                reportRepository.save(report);
            }
        } finally {
            currentThread.setContextClassLoader(previousClassLoader);
        }
    }

    @Override
    public Report getReport(Long reportId) {
        return reportRepository.findById(reportId).orElse(null);
    }

    @Override
    public List<Report> getAllReports() {
        List<Report> reports = new ArrayList<>();
        reportRepository.findAll().forEach(reports::add);
        reports.sort(Comparator.comparing(Report::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        return reports;
    }

    /**
     * Определяет название браузера по строке заголовка {@code User-Agent}.
     *
     * @param userAgent строка заголовка {@code User-Agent}
     * @return человекочитаемое название браузера
     */
    public static String detectBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return UNKNOWN_BROWSER;
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);
        if (ua.contains("edg/") || ua.contains("edge/")) {
            return "Microsoft Edge";
        }
        if (ua.contains("opr/") || ua.contains("opera")) {
            return "Opera";
        }
        if (ua.contains("yabrowser")) {
            return "Яндекс.Браузер";
        }
        if (ua.contains("chrome/") || ua.contains("crios/")) {
            return "Google Chrome";
        }
        if (ua.contains("firefox/") || ua.contains("fxios/")) {
            return "Mozilla Firefox";
        }
        if (ua.contains("safari/")) {
            return "Safari";
        }
        return "Другой";
    }
}