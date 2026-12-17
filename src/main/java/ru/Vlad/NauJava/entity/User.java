package ru.Vlad.NauJava.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;

/**
 * Сущность пользователя системы, хранящая учётные данные, роль и дату регистрации.
 */
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(name = "password_hash")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role;

    @Column (name = "created_at")
    private Instant createdAt;

    @JsonIgnore
    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL)
    private List<Packet> packets;

    /** Создаёт пустой экземпляр пользователя. */
    public User(){
    }

    /**
     * Создаёт пользователя с заданными полями.
     *
     * @param id           идентификатор
     * @param username     логин пользователя
     * @param passwordHash BCrypt-хэш пароля
     * @param role         роль пользователя
     * @param createdAt    время регистрации
     * @param packets      список пакетов пользователя
     */
    public User(Long id, String username, String passwordHash, Role role, Instant createdAt, List<Packet> packets) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = createdAt;
        this.packets = packets;
    }

    /**
     * Возвращает идентификатор пользователя.
     *
     * @return идентификатор пользователя
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор пользователя.
     *
     * @param id идентификатор пользователя
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Возвращает логин пользователя.
     *
     * @return логин пользователя
     */
    public String getUsername() {
        return username;
    }

    /**
     * Устанавливает логин пользователя.
     *
     * @param username логин пользователя
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Возвращает хэш пароля.
     *
     * @return хэш пароля
     */
    public String getPassword() {
        return passwordHash;
    }

    /**
     * Устанавливает хэш пароля.
     *
     * @param passwordHash хэш пароля
     */
    public void setPassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Возвращает дату и время регистрации.
     *
     * @return дата и время регистрации
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Устанавливает дату и время регистрации.
     *
     * @param createdAt дата и время регистрации
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Возвращает список пакетов пользователя.
     *
     * @return список пакетов пользователя
     */
    public List<Packet> getPackets() {
        return packets;
    }

    /**
     * Устанавливает список пакетов пользователя.
     *
     * @param packets список пакетов пользователя
     */
    public void setPackets(List<Packet> packets) {
        this.packets = packets;
    }

    /**
     * Возвращает роль пользователя.
     *
     * @return роль пользователя
     */
    public Role getRole() {
        return role;
    }

    /**
     * Устанавливает роль пользователя.
     *
     * @param role роль пользователя
     */
    public void setRole(Role role) {
        this.role = role;
    }
}
