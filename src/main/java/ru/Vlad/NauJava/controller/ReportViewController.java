package ru.Vlad.NauJava.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.Vlad.NauJava.service.ReportService;

import java.security.Principal;

/**
 * Веб-контроллер административной панели управления аналитическими отчётами.
 */
@Controller
@RequestMapping("/custom/reports")
public class ReportViewController {

    private final ReportService reportService;

    /**
     * Создаёт веб-контроллер панели отчётов.
     *
     * @param reportService сервис управления отчётами
     */
    @Autowired
    public ReportViewController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Отображает страницу списка отчётов и кнопку запуска новой генерации.
     *
     * @param model     модель представления
     * @param principal текущий авторизованный администратор
     * @return имя шаблона {@code reportsAdmin}
     */
    @GetMapping("/panel")
    public String reportsPanel(Model model, Principal principal) {
        model.addAttribute("reports", reportService.getAllReports());
        model.addAttribute("username", principal.getName());
        return "reportsAdmin";
    }

    /**
     * Запускает асинхронное формирование нового отчёта и возвращает пользователя на панель отчётов.
     *
     * @param redirectAttributes атрибуты редиректа для уведомления о запуске
     * @return перенаправление на панель отчётов
     */
    @PostMapping("/panel/create")
    public String createReportFromPanel(RedirectAttributes redirectAttributes) {
        Long reportId = reportService.createReport();
        reportService.generateReportAsync(reportId);
        redirectAttributes.addFlashAttribute("successMessage",
                "Запущено формирование отчёта #" + reportId + ". Обновите страницу через пару секунд, чтобы увидеть готовый статус.");
        return "redirect:/custom/reports/panel";
    }
}
