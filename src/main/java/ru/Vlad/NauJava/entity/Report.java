package ru.Vlad.NauJava.entity;

import jakarta.persistence.*;

/**
 * Сущность аналитического отчёта о состоянии системы в формате HTML.
 */
@Entity
@Table(name = "reports")
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportStatus status;

    @Column(columnDefinition = "TEXT")
    private String content;

    /** Создаёт пустой экземпляр отчёта. */
    public Report() {
    }

    /**
     * Создаёт отчёт с начальным статусом.
     *
     * @param status статус отчёта
     */
    public Report(ReportStatus status) {
        this.status = status;
    }

    /**
     * Возвращает идентификатор отчёта.
     *
     * @return идентификатор отчёта
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор отчёта.
     *
     * @param id идентификатор отчёта
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Возвращает статус формирования отчёта.
     *
     * @return статус формирования отчёта
     */
    public ReportStatus getStatus() {
        return status;
    }

    /**
     * Устанавливает статус формирования отчёта.
     *
     * @param status статус формирования отчёта
     */
    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    /**
     * Возвращает HTML-содержимое отчёта.
     *
     * @return HTML-содержимое отчёта
     */
    public String getContent() {
        return content;
    }

    /**
     * Устанавливает HTML-содержимое отчёта.
     *
     * @param content HTML-содержимое отчёта
     */
    public void setContent(String content) {
        this.content = content;
    }
}