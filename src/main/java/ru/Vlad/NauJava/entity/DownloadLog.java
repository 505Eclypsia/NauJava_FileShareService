package ru.Vlad.NauJava.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;


/**
 * Сущность записи журнала гостевого скачивания по публичной ссылке.
 */
@Entity
@Table(name="download_logs")
public class DownloadLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ip_adress")
    private String ipAdress;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "created_at")
    private Instant createdAt;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "share_link_id", nullable = false)
    private ShareLink shareLink;

    /** Создаёт пустую запись журнала загрузок. */
    public DownloadLog(){
    }

    /**
     * Создаёт запись журнала загрузок с заданными параметрами.
     *
     * @param id        идентификатор записи
     * @param ipAdress  IP-адрес клиента
     * @param userAgent заголовок User-Agent клиента
     * @param createdAt время скачивания
     * @param shareLink ссылка, по которой выполнено скачивание
     */
    public DownloadLog(Long id, String ipAdress, String userAgent, Instant createdAt, ShareLink shareLink) {
        this.id = id;
        this.ipAdress = ipAdress;
        this.userAgent = userAgent;
        this.createdAt = createdAt;
        this.shareLink = shareLink;
    }

    /** @return идентификатор записи */
    public Long getId() {
        return id;
    }

    /** @param id идентификатор записи */
    public void setId(Long id) {
        this.id = id;
    }

    /** @return IP-адрес клиента */
    public String getIpAdress() {
        return ipAdress;
    }

    /** @param ipAdress IP-адрес клиента */
    public void setIpAdress(String ipAdress) {
        this.ipAdress = ipAdress;
    }

    /** @return заголовок User-Agent клиента */
    public String getUserAgent() {
        return userAgent;
    }

    /** @param userAgent заголовок User-Agent клиента */
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    /** @return время скачивания */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @param createdAt время скачивания */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** @return ссылка доступа */
    public ShareLink getShareLink() {
        return shareLink;
    }

    /** @param shareLink ссылка доступа */
    public void setShareLink(ShareLink shareLink) {
        this.shareLink = shareLink;
    }
}
