package ru.Vlad.NauJava.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;


/**
 * Сущность публичной ссылки доступа к пакету файлов с опциональными сроком действия и лимитом скачиваний.
 */
@Entity
@Table(name = "share_links")
public class ShareLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "download_code", unique = true)
    private String code;

    @Column(name = "max_downloads")
    private Integer maxDownloads;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at")
    private Instant createdAt;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name="packet_id", nullable = false)
    private Packet packet;

    @OneToMany(mappedBy = "shareLink", cascade = CascadeType.ALL)
    private List<DownloadLog> downloadLogs;

    /** Создаёт пустой экземпляр ссылки доступа. */
    public ShareLink(){
    }

    /**
     * Создаёт ссылку доступа с заданными параметрами.
     *
     * @param id           идентификатор ссылки
     * @param code         уникальный код ссылки
     * @param maxDownloads максимальное число скачиваний (может быть {@code null})
     * @param expiresAt    срок окончания действия (может быть {@code null})
     * @param createdAt    время создания
     * @param packet       целевой пакет
     * @param downloadLogs журнал скачиваний по ссылке
     */
    public ShareLink(Long id, String code, Integer maxDownloads, Instant expiresAt, Instant createdAt, Packet packet, List<DownloadLog> downloadLogs) {
        this.id = id;
        this.code = code;
        this.maxDownloads = maxDownloads;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
        this.packet = packet;
        this.downloadLogs = downloadLogs;
    }

    /**
     * Возвращает идентификатор ссылки.
     *
     * @return идентификатор ссылки
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор ссылки.
     *
     * @param id идентификатор ссылки
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Возвращает уникальный код ссылки.
     *
     * @return уникальный код ссылки
     */
    public String getCode() {
        return code;
    }

    /**
     * Устанавливает уникальный код ссылки.
     *
     * @param code уникальный код ссылки
     */
    public void setCode(String code) {
        this.code = code;
    }

    /**
     * Возвращает лимит скачиваний.
     *
     * @return лимит скачиваний или {@code null}, если без лимита
     */
    public Integer getMaxDownloads() {
        return maxDownloads;
    }

    /**
     * Устанавливает лимит скачиваний.
     *
     * @param maxDownloads лимит скачиваний или {@code null}
     */
    public void setMaxDownloads(Integer maxDownloads) {
        this.maxDownloads = maxDownloads;
    }

    /**
     * Возвращает дату окончания действия ссылки.
     *
     * @return дата окончания действия или {@code null}, если бессрочная
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    /**
     * Устанавливает дату окончания действия ссылки.
     *
     * @param expiresAt дата окончания действия или {@code null}
     */
    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    /**
     * Возвращает время создания ссылки.
     *
     * @return время создания ссылки
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Устанавливает время создания ссылки.
     *
     * @param createdAt время создания ссылки
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Возвращает пакет, на который ведёт ссылка.
     *
     * @return пакет, на который ведёт ссылка
     */
    public Packet getPacket() {
        return packet;
    }

    /**
     * Устанавливает пакет, на который ведёт ссылка.
     *
     * @param packet пакет, на который ведёт ссылка
     */
    public void setPacket(Packet packet) {
        this.packet = packet;
    }

    /**
     * Возвращает список записей журнала скачиваний.
     *
     * @return список записей журнала скачиваний
     */
    public List<DownloadLog> getDownloadLogs() {
        return downloadLogs;
    }

    /**
     * Устанавливает список записей журнала скачиваний.
     *
     * @param downloadLogs список записей журнала скачиваний
     */
    public void setDownloadLogs(List<DownloadLog> downloadLogs) {
        this.downloadLogs = downloadLogs;
    }
}
