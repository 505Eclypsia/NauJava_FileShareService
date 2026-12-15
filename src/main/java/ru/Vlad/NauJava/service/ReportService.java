package ru.Vlad.NauJava.service;

import ru.Vlad.NauJava.entity.Report;

import java.util.List;

/**
 * Сервис для создания, асинхронной генерации и получения аналитических отчётов системы.
 */
public interface ReportService {

    /**
     * Создаёт новую запись отчёта со статусом {@code CREATED}.
     *
     * @return идентификатор созданного отчёта
     */
    Long createReport();

    /**
     * Запускает асинхронное формирование содержимого отчёта по статистике системы.
     *
     * @param reportId идентификатор отчёта
     */
    void generateReportAsync(Long reportId);

    /**
     * Возвращает отчёт по его идентификатору.
     *
     * @param reportId идентификатор отчёта
     * @return найденный отчёт или {@code null}, если отчёт не существует
     */
    Report getReport(Long reportId);

    /**
     * Возвращает список всех отчётов в порядке убывания идентификатора.
     *
     * @return список отчётов
     */
    List<Report> getAllReports();
}