package ru.Vlad.NauJava.rest;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.web.MockMultipartFile;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.Role;
import ru.Vlad.NauJava.entity.ShareLink;
import ru.Vlad.NauJava.entity.User;
import ru.Vlad.NauJava.repository.DownloadLogRepository;
import ru.Vlad.NauJava.repository.ReportRepository;
import ru.Vlad.NauJava.repository.UserRepository;
import ru.Vlad.NauJava.service.FileService;
import ru.Vlad.NauJava.service.PacketService;
import ru.Vlad.NauJava.service.ShareLinkService;
import ru.Vlad.NauJava.service.UserService;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ShareAndReportIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PacketService packetService;

    @Autowired
    private FileService fileService;

    @Autowired
    private ShareLinkService shareLinkService;

    @Autowired
    private DownloadLogRepository downloadLogRepository;

    @Autowired
    private ReportRepository reportRepository;

    private String ownerUsername;
    private Packet packet;
    private FileItem uploadedFile;
    private ShareLink limitedLink;
    private Long createdReportId;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;

        ownerUsername = "share-test-user-" + UUID.randomUUID();
        userService.addUser(ownerUsername, "secret123");

        packet = packetService.createPacket("IntegrationPacket", ownerUsername);
        MockMultipartFile multipartFile = new MockMultipartFile(
                "files",
                "hello.txt",
                "text/plain",
                "Hello FileShareService".getBytes(StandardCharsets.UTF_8)
        );
        uploadedFile = fileService.uploadFile(packet.getStorageUUID(), multipartFile, ownerUsername);
        limitedLink = shareLinkService.createShareLink(
                packet.getStorageUUID(),
                1,
                Instant.now().plus(1, ChronoUnit.DAYS),
                ownerUsername
        );
    }

    @AfterEach
    void tearDown() {
        if (packet != null) {
            packetService.deletePacket(packet.getId());
        }
        User owner = userService.findByUsername(ownerUsername);
        if (owner != null) {
            userRepository.deleteById(owner.getId());
        }
        if (createdReportId != null) {
            reportRepository.deleteById(createdReportId);
        }
    }

    @Test
    void publicSharePage_validCode_returns200WithPacketInfo() {
        given()
                .when().get("/share/" + limitedLink.getCode())
                .then().statusCode(200)
                .body(containsString("IntegrationPacket"))
                .body(containsString("hello.txt"));
    }

    @Test
    void publicShareDownload_logsDownloadAndEnforcesLimit404() throws Exception {
        Response response = given()
                .header("User-Agent", "Mozilla/5.0 Chrome/120.0.0.0 Safari/537.36")
                .when().get("/share/" + limitedLink.getCode() + "/download")
                .then().statusCode(200)
                .contentType("application/zip")
                .extract().response();

        byte[] zipBytes = response.asByteArray();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry = zis.getNextEntry();
            Assertions.assertNotNull(entry);
            Assertions.assertEquals("hello.txt", entry.getName());
            String content = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
            Assertions.assertEquals("Hello FileShareService", content);
        }

        Assertions.assertEquals(1L, downloadLogRepository.countByShareLink(limitedLink));

        given()
                .when().get("/share/" + limitedLink.getCode() + "/download")
                .then().statusCode(404)
                .contentType(containsString("text/html"));
    }

    @Test
    void publicSharePage_unknownCode_returns404HtmlPage() {
        given()
                .when().get("/share/nonexistent-code-999")
                .then().statusCode(404)
                .contentType(containsString("text/html"));
    }

    @Test
    void ownerDownload_singleFileAndZip_succeedWithoutDownloadLog() {
        long logsBefore = downloadLogRepository.countByShareLink(limitedLink);

        given().auth().preemptive().basic(ownerUsername, "secret123")
                .when().get("/custom/packets/view/" + packet.getStorageUUID() + "/files/" + uploadedFile.getId() + "/download")
                .then().statusCode(200)
                .body(containsString("Hello FileShareService"));

        given().auth().preemptive().basic(ownerUsername, "secret123")
                .when().get("/custom/packets/view/" + packet.getStorageUUID() + "/download")
                .then().statusCode(200)
                .contentType("application/zip");

        Assertions.assertEquals(logsBefore, downloadLogRepository.countByShareLink(limitedLink));
    }

    @Test
    void reportsEndpoints_requireAdminRole() {
        given().auth().preemptive().basic(ownerUsername, "secret123")
                .when().post("/custom/reports")
                .then().statusCode(403);

        given().auth().preemptive().basic(ownerUsername, "secret123")
                .when().get("/custom/reports/panel")
                .then().statusCode(403);

        Response adminResponse = given().auth().preemptive().basic("admin", "admin")
                .when().post("/custom/reports")
                .then().statusCode(200)
                .body("reportId", notNullValue())
                .extract().response();

        createdReportId = adminResponse.jsonPath().getLong("reportId");

        given().auth().preemptive().basic("admin", "admin")
                .when().get("/custom/reports/panel")
                .then().statusCode(200)
                .body(containsString("Аналитические отчёты"));

        String reportHtml = "";
        for (int i = 0; i < 30; i++) {
            reportHtml = given().auth().preemptive().basic("admin", "admin")
                    .when().get("/custom/reports/" + createdReportId)
                    .then().statusCode(200)
                    .extract().asString();
            if (reportHtml.contains("Всего скачиваний по ссылкам")) {
                break;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        Assertions.assertTrue(reportHtml.contains("Всего скачиваний по ссылкам"));
        Assertions.assertTrue(reportHtml.contains("Самый популярный браузер"));
    }
}
