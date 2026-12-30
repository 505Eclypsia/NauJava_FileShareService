package ru.Vlad.NauJava.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import ru.Vlad.NauJava.entity.DownloadLog;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.repository.DownloadLogRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;

class DownloadLogStorageImplTest {

    @Test
    void jpaFallback_delegatesToDownloadLogRepositoryWhenYdbUrlIsBlank() {
        DownloadLogRepository repo = Mockito.mock(DownloadLogRepository.class);
        DownloadLogStorageImpl storage = new DownloadLogStorageImpl(repo, "", "download_logs_ydb");

        Assertions.assertFalse(storage.isYdbEnabled());

        ShareLink link = new ShareLink();
        link.setId(42L);

        Mockito.when(repo.countByShareLink(link)).thenReturn(3L);
        Assertions.assertEquals(3L, storage.countByShareLink(link));

        Instant now = Instant.now();
        storage.save(link, "10.0.0.1", "Mozilla/5.0 Chrome/120.0", now);

        ArgumentCaptor<DownloadLog> captor = ArgumentCaptor.forClass(DownloadLog.class);
        Mockito.verify(repo).save(captor.capture());
        Assertions.assertEquals(link, captor.getValue().getShareLink());
        Assertions.assertEquals("10.0.0.1", captor.getValue().getIpAdress());
        Assertions.assertEquals("Mozilla/5.0 Chrome/120.0", captor.getValue().getUserAgent());
        Assertions.assertEquals(now, captor.getValue().getCreatedAt());

        DownloadLog log = new DownloadLog();
        log.setUserAgent("Firefox/122.0");
        Mockito.when(repo.findAll()).thenReturn(List.of(log));
        Assertions.assertEquals(List.of("Firefox/122.0"), storage.findAllUserAgents());
    }

    @Test
    void ydbMode_initializesTableAndExecutesParameterizedQueries() throws Exception {
        DownloadLogRepository repo = Mockito.mock(DownloadLogRepository.class);
        Connection conn = Mockito.mock(Connection.class);
        Statement ddlStmt = Mockito.mock(Statement.class);
        PreparedStatement countStmt = Mockito.mock(PreparedStatement.class);
        PreparedStatement insertStmt = Mockito.mock(PreparedStatement.class);
        PreparedStatement agentsStmt = Mockito.mock(PreparedStatement.class);
        PreparedStatement deleteStmt = Mockito.mock(PreparedStatement.class);
        ResultSet countRs = Mockito.mock(ResultSet.class);
        ResultSet agentsRs = Mockito.mock(ResultSet.class);

        Mockito.when(conn.createStatement()).thenReturn(ddlStmt);
        Mockito.when(conn.prepareStatement(contains("SELECT COUNT(*)"))).thenReturn(countStmt);
        Mockito.when(conn.prepareStatement(contains("INSERT INTO"))).thenReturn(insertStmt);
        Mockito.when(conn.prepareStatement(contains("SELECT user_agent"))).thenReturn(agentsStmt);
        Mockito.when(conn.prepareStatement(contains("DELETE FROM"))).thenReturn(deleteStmt);

        Mockito.when(countStmt.executeQuery()).thenReturn(countRs);
        Mockito.when(countRs.next()).thenReturn(true);
        Mockito.when(countRs.getLong(1)).thenReturn(5L);

        Mockito.when(agentsStmt.executeQuery()).thenReturn(agentsRs);
        Mockito.when(agentsRs.next()).thenReturn(true, true, false);
        Mockito.when(agentsRs.getString(1)).thenReturn("Chrome/120.0", "YaBrowser/24.1");

        DownloadLogStorageImpl storage = new DownloadLogStorageImpl(
                repo,
                "jdbc:ydb:grpcs://ydb.serverless.yandexcloud.net:2135/ru-central1/b1g/etn?useMetadata=true",
                "download_logs_ydb",
                () -> conn
        );

        Assertions.assertTrue(storage.isYdbEnabled());

        ShareLink link = new ShareLink();
        link.setId(7L);
        link.setCode("shareCode1");

        Assertions.assertEquals(5L, storage.countByShareLink(link));
        Mockito.verify(ddlStmt).execute(contains("CREATE TABLE IF NOT EXISTS download_logs_ydb"));
        Mockito.verify(countStmt).setLong(1, 7L);

        Instant now = Instant.ofEpochMilli(1700000000000L);
        storage.save(link, "192.168.1.5", "Chrome/120.0", now);
        Mockito.verify(insertStmt).setString(Mockito.eq(1), Mockito.anyString());
        Mockito.verify(insertStmt).setLong(2, 7L);
        Mockito.verify(insertStmt).setString(3, "shareCode1");
        Mockito.verify(insertStmt).setString(4, "192.168.1.5");
        Mockito.verify(insertStmt).setString(5, "Chrome/120.0");
        Mockito.verify(insertStmt).setLong(6, 1700000000000L);
        Mockito.verify(insertStmt).executeUpdate();

        Assertions.assertEquals(List.of("Chrome/120.0", "YaBrowser/24.1"), storage.findAllUserAgents());

        storage.deleteByShareLinkId(7L);
        Mockito.verify(deleteStmt).setLong(1, 7L);
        Mockito.verify(deleteStmt).executeUpdate();

        Mockito.verifyNoInteractions(repo);
    }

    @Test
    void invalidTableName_throwsIllegalArgumentException() {
        DownloadLogRepository repo = Mockito.mock(DownloadLogRepository.class);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new DownloadLogStorageImpl(repo, "jdbc:ydb:...", "bad; DROP TABLE users;"));
    }
}
