package ru.Vlad.NauJava.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Сущность пакета файлов, объединяющая загруженные файлы и ссылки доступа под уникальным {@code storageUUID}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Entity
@Table(name = "packets")
public class Packet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String name;

    @Column(name = "storage_uuid", unique = true)
    private UUID storageUUID;

    @Column(name = "changed_at")
    private Instant changedAt;

    @Column(name = "created_at")
    private Instant createdAt;

    @ManyToOne
    @JoinColumn(name = "owner_id", nullable = true)
    private User owner;

    @OneToMany(mappedBy = "packet", cascade = CascadeType.ALL)
    private List<FileItem> files;

    @OneToMany(mappedBy = "packet", cascade = CascadeType.ALL)
    private List<ShareLink> shareLinks;

    /** Создаёт пустой экземпляр пакета. */
    public Packet(){
    }

    /**
     * Создаёт пакет с заданными параметрами.
     *
     * @param id          идентификатор пакета
     * @param name        название пакета
     * @param storageUUID UUID каталога пакета на диске
     * @param changedAt   время последнего изменения
     * @param createdAt   время создания
     * @param owner       владелец пакета
     * @param files       файлы пакета
     * @param shareLinks  публичные ссылки доступа
     */
    public Packet(Long id, String name, UUID storageUUID, Instant changedAt, Instant createdAt, User owner, List<FileItem> files, List<ShareLink> shareLinks) {
        this.id = id;
        this.name = name;
        this.storageUUID = storageUUID;
        this.changedAt = changedAt;
        this.createdAt = createdAt;
        this.owner = owner;
        this.files = files;
        this.shareLinks = shareLinks;
    }

    /**
     * Возвращает идентификатор пакета.
     *
     * @return идентификатор пакета
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор пакета.
     *
     * @param id идентификатор пакета
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Возвращает название пакета.
     *
     * @return название пакета
     */
    public String getName() {
        return name;
    }

    /**
     * Устанавливает название пакета.
     *
     * @param name название пакета
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Возвращает UUID каталога хранения.
     *
     * @return UUID каталога хранения
     */
    public UUID getStorageUUID() {
        return storageUUID;
    }

    /**
     * Устанавливает UUID каталога хранения.
     *
     * @param storageUUID UUID каталога хранения
     */
    public void setStorageUUID(UUID storageUUID) {
        this.storageUUID = storageUUID;
    }

    /**
     * Возвращает время последнего изменения.
     *
     * @return время последнего изменения
     */
    public Instant getChangedAt() {
        return changedAt;
    }

    /**
     * Устанавливает время последнего изменения.
     *
     * @param changedAt время последнего изменения
     */
    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    /**
     * Возвращает время создания пакета.
     *
     * @return время создания пакета
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Устанавливает время создания пакета.
     *
     * @param createdAt время создания пакета
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Возвращает владельца пакета.
     *
     * @return владелец пакета
     */
    public User getOwner() {
        return owner;
    }

    /**
     * Устанавливает владельца пакета.
     *
     * @param owner владелец пакета
     */
    public void setOwner(User owner) {
        this.owner = owner;
    }

    /**
     * Возвращает список файлов в пакете.
     *
     * @return список файлов в пакете
     */
    public List<FileItem> getFiles() {
        return files;
    }

    /**
     * Устанавливает список файлов в пакете.
     *
     * @param files список файлов в пакете
     */
    public void setFiles(List<FileItem> files) {
        this.files = files;
    }

    /**
     * Возвращает список ссылок доступа пакета.
     *
     * @return список ссылок доступа пакета
     */
    public List<ShareLink> getShareLinks() {
        return shareLinks;
    }

    /**
     * Устанавливает список ссылок доступа пакета.
     *
     * @param shareLinks список ссылок доступа пакета
     */
    public void setShareLinks(List<ShareLink> shareLinks) {
        this.shareLinks = shareLinks;
    }
}
