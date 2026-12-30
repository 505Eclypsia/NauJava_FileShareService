package ru.Vlad.NauJava.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.Vlad.NauJava.entity.DownloadLog;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.repository.DownloadLogRepository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Реализация {@link DownloadLogStorage}, использующая Yandex Serverless YDB по JDBC при заданном
 * {@code app.ydb.jdbc-url} или локальный репозиторий PostgreSQL {@link DownloadLogRepository} по умолчанию.
 */
@Service
public class DownloadLogStorageImpl implements DownloadLogStorage {

    private static final Logger log = LoggerFactory.getLogger(DownloadLogStorageImpl.class);

    @FunctionalInterface
    interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    private final DownloadLogRepository downloadLogRepository;
    private final String ydbJdbcUrl;
    private final String tableName;
    private final ConnectionSupplier connectionSupplier;
    private volatile boolean tableInitialized;

    /**
     * Создаёт хранилище журнала скачиваний с параметрами из конфигурации приложения.
     *
     * @param downloadLogRepository JPA-репозиторий журнала скачиваний (локальный fallback)
     * @param ydbJdbcUrl            JDBC URL подключения к Serverless YDB (может быть пустым)
     * @param ydbTableName          имя таблицы журнала скачиваний в YDB
     */
    @Autowired
    public DownloadLogStorageImpl(DownloadLogRepository downloadLogRepository,
                                  @Value("${app.ydb.jdbc-url:}") String ydbJdbcUrl,
                                  @Value("${app.ydb.table-name:download_logs_ydb}") String ydbTableName) {
        this(
                downloadLogRepository,
                ydbJdbcUrl,
                ydbTableName,
                () -> openYdbConnection(ydbJdbcUrl)
        );
    }

    private static Connection openYdbConnection(String jdbcUrl) throws SQLException {
        try {
            Class.forName("tech.ydb.jdbc.YdbDriver");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("Драйвер tech.ydb.jdbc.YdbDriver не найден в classpath", ex);
        }
        return DriverManager.getConnection(jdbcUrl);
    }

    DownloadLogStorageImpl(DownloadLogRepository downloadLogRepository,
                           String ydbJdbcUrl,
                           String ydbTableName,
                           ConnectionSupplier connectionSupplier) {
        this.downloadLogRepository = downloadLogRepository;
        this.ydbJdbcUrl = ydbJdbcUrl != null ? ydbJdbcUrl.trim() : "";
        String candidateTable = (ydbTableName != null && !ydbTableName.isBlank())
                ? ydbTableName.trim()
                : "download_logs_ydb";
        if (!candidateTable.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
            throw new IllegalArgumentException("Некорректное имя таблицы YDB: " + candidateTable);
        }
        this.tableName = candidateTable;
        this.connectionSupplier = connectionSupplier;
    }

    /**
     * Инициализирует таблицу журнала скачиваний в Serverless YDB при запуске приложения, если YDB настроен.
     */
    @PostConstruct
    public void initSchemaIfEnabled() {
        if (!isYdbEnabled()) {
            return;
        }
        try {
            ensureTableExists();
            log.info("Хранилище журнала скачиваний Serverless YDB готово (таблица {}).", tableName);
        } catch (Exception ex) {
            log.warn("Не удалось сразу инициализировать таблицу {} в Serverless YDB: {}", tableName, ex.getMessage(), ex);
        }
    }

    /**
     * Проверяет, активно ли облачное хранилище Serverless YDB.
     *
     * @return {@code true}, если задан JDBC URL YDB
     */
    public boolean isYdbEnabled() {
        return !ydbJdbcUrl.isEmpty();
    }

    @Override
    public long countByShareLink(ShareLink shareLink) {
        if (!isYdbEnabled()) {
            return downloadLogRepository.countByShareLink(shareLink);
        }
        if (shareLink == null || shareLink.getId() == null) {
            return 0L;
        }
        ensureTableExists();
        String sql = "SELECT COUNT(*) FROM " + tableName + " WHERE share_link_id = ?";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, shareLink.getId());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException ex) {
            log.error("Ошибка подсчёта скачиваний в YDB: {}", ex.getMessage(), ex);
            throw new IllegalStateException("Ошибка подсчёта скачиваний в YDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(ShareLink shareLink, String ipAddress, String userAgent, Instant createdAt) {
        if (!isYdbEnabled()) {
            DownloadLog entity = new DownloadLog();
            entity.setShareLink(shareLink);
            entity.setCreatedAt(createdAt);
            entity.setIpAdress(ipAddress);
            entity.setUserAgent(userAgent);
            downloadLogRepository.save(entity);
            return;
        }
        if (shareLink == null || shareLink.getId() == null) {
            throw new IllegalArgumentException("Для сохранения записи в YDB требуется сохранённая ссылка доступа.");
        }
        ensureTableExists();
        String sql = "INSERT INTO " + tableName
                + " (id, share_link_id, share_code, ip_address, user_agent, created_at_millis) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setLong(2, shareLink.getId());
            ps.setString(3, safeString(shareLink.getCode()));
            ps.setString(4, safeString(ipAddress));
            ps.setString(5, safeString(userAgent));
            ps.setLong(6, createdAt != null ? createdAt.toEpochMilli() : System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException ex) {
            log.error("Ошибка записи скачивания в YDB: {}", ex.getMessage(), ex);
            throw new IllegalStateException("Ошибка записи скачивания в YDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<String> findAllUserAgents() {
        List<String> agents = new ArrayList<>();
        if (!isYdbEnabled()) {
            for (DownloadLog entry : downloadLogRepository.findAll()) {
                agents.add(entry.getUserAgent());
            }
            return agents;
        }
        ensureTableExists();
        String sql = "SELECT user_agent FROM " + tableName;
        try (Connection conn = connectionSupplier.get();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                agents.add(rs.getString(1));
            }
            return agents;
        } catch (SQLException ex) {
            log.error("Ошибка чтения статистики скачиваний из YDB: {}", ex.getMessage(), ex);
            throw new IllegalStateException("Ошибка чтения статистики скачиваний из YDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteByShareLinkId(Long shareLinkId) {
        if (!isYdbEnabled() || shareLinkId == null) {
            return;
        }
        ensureTableExists();
        String sql = "DELETE FROM " + tableName + " WHERE share_link_id = ?";
        try (Connection conn = connectionSupplier.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, shareLinkId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            log.warn("Не удалось удалить записи YDB для ссылки {}: {}", shareLinkId, ex.getMessage());
        }
    }

    private void ensureTableExists() {
        if (tableInitialized) {
            return;
        }
        synchronized (this) {
            if (tableInitialized) {
                return;
            }
            String ddl = "CREATE TABLE IF NOT EXISTS " + tableName + " ("
                    + "id Utf8 NOT NULL, "
                    + "share_link_id Int64, "
                    + "share_code Utf8, "
                    + "ip_address Utf8, "
                    + "user_agent Utf8, "
                    + "created_at_millis Int64, "
                    + "PRIMARY KEY (id))";
            try (Connection conn = connectionSupplier.get();
                 Statement stmt = conn.createStatement()) {
                stmt.execute(ddl);
                tableInitialized = true;
            } catch (SQLException ex) {
                log.error("Ошибка DDL при создании таблицы {} в Serverless YDB: {}", tableName, ex.getMessage(), ex);
                throw new IllegalStateException("Не удалось создать таблицу в Serverless YDB (" + tableName + "): " + ex.getMessage(), ex);
            }
        }
    }

    private String safeString(String value) {
        return value != null ? value : "";
    }
}
