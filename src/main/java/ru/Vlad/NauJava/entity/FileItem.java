package ru.Vlad.NauJava.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;


/**
 * Сущность файла, загруженного пользователем в конкретный пакет.
 */
@Entity
@Table(name = "files")
public class FileItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String name;

    @Column(name="size_bytes")
    private Long sizeBytes;

    @Column(name="created_at")
    private Instant createdAt;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name="packet_id", nullable = false)
    private Packet packet;


    /** Создаёт пустой экземпляр файла. */
    public FileItem(){
    }

    /**
     * Создаёт описание файла с заданными параметрами.
     *
     * @param id        идентификатор файла
     * @param name      имя файла
     * @param sizeBytes размер файла в байтах
     * @param createdAt время загрузки
     */
    public FileItem(Long id, String name, Long sizeBytes, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
    }

    /** @return идентификатор файла */
    public Long getId() {
        return id;
    }

    /** @param id идентификатор файла */
    public void setId(Long id) {
        this.id = id;
    }

    /** @return имя файла */
    public String getName() {
        return name;
    }

    /** @param name имя файла */
    public void setName(String name) {
        this.name = name;
    }

    /** @return размер файла в байтах */
    public Long getSizeBytes() {
        return sizeBytes;
    }

    /** @param sizeBytes размер файла в байтах */
    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    /** @return время загрузки файла */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @param createdAt время загрузки файла */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** @return пакет, к которому относится файл */
    public Packet getPacket() {
        return packet;
    }

    /** @param packet пакет, к которому относится файл */
    public void setPacket(Packet packet) {
        this.packet = packet;
    }

    /** @return строковое представление файла */
    @Override
    public String toString() {
        return "Файл [ID: " + id +
                ", Имя: '" + name + '\'' +
                ", Размер: " + sizeBytes + " байт" +
                ", Дата: " + createdAt + "]";
    }
}
